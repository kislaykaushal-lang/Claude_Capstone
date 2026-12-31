# Expense Reimbursement Management System — Architecture

**Status:** Revision 3, approved on 2026-12-31. Applies the design-review dispositions in `design-review.md` (see §14). Source: `requirements.md` in this folder (approved 2026-12-30). Items marked **[Pn]** were proposals, approved with this document (§13). Nothing is implemented.

## 1. Overview

One Spring Boot application in `backend/` **[P1]**: a single Maven module, Java 21, embedded in-memory H2, REST API under `/api/v1`. No broker, cache, scheduler, external services or UI.

Dependencies: Spring Boot web, data-jpa, validation, security, OAuth2 resource server (JWT signing and verification), H2, spring-boot-starter-test, spring-security-test, JaCoCo. Use the latest supported Spring Boot GA line; the exact version (not yet verified) is pinned in the implementation plan.

## 2. Components

Packages are by feature, each controller → transactional service → repository. Pure rules live in `domain` subpackages with no Spring or JPA calls.

| Component | Owns |
|---|---|
| `security` | Token issue/verification, current user per request, role checks, password hashing |
| `org` | Users, roles, departments, reporting lines, cycle check, deactivation |
| `policy` | Categories, limits, receipt threshold, submission window |
| `claim` | Claims, line items, reference, total, state machine, submission validation, duplicates, visibility, approver queues, search, Finance eligibility |
| `receipt` | Upload checks, storage, retrieval, removal |
| `approval` | Manager and Finance decisions, segregation of duties |
| `payment` | Payment recording and uniqueness |
| `notification` | Notification records; own-record read and mark |
| `audit` | Append-only writing, history and audit queries |
| `reporting` | Totals and approved-unpaid list |
| `common` | Error mapping, correlation id, pagination limits, `Clock`, seed data |

```mermaid
flowchart TB
  Client[API client] --> Filters[Correlation and security filters]
  subgraph App[Spring Boot application]
    Filters --> Web[REST controllers]
    Web --> Claim[claim]
    Web --> Receipt[receipt]
    Web --> Approval[approval]
    Web --> Payment[payment]
    Web --> Org[org]
    Web --> Policy[policy]
    Web --> Reporting[reporting]
    Web --> Notif[notification]
    Web --> Audit[audit]
    Receipt --> Claim
    Approval --> Claim
    Payment --> Claim
    Claim --> Org
    Claim --> Policy
    Reporting --> Claim
    Claim --> Audit
    Receipt --> Audit
    Approval --> Audit
    Payment --> Audit
    Org --> Audit
    Policy --> Audit
    Claim --> Notif
    Approval --> Notif
    Payment --> Notif
  end
  App --> H2[(H2 in memory)]
```

Key contracts:
- `ClaimStateMachine.next(status, action)` returns the new status or raises `INVALID_STATE`; it is the only transition table.
- `PolicyValidator.validate(claim, settings, today)` returns all violations.
- `ClaimVisibility` gives `canView(user, claim)` and the matching query predicate; it is the only visibility rule.
- `claim` declares `ReceiptLookup` (has a receipt, remove receipts of an item) and `receipt` implements it, so packages depend only `receipt` → `claim`.
- `FinanceEligibility.canDecide(user, claim)` (active Finance user, not the owner, never manager-approved this claim) lives in `claim`, reads `managerApproverIds`, and drives the finance queue, the decision and its notifications.
- `AuditRecorder` and `NotificationRecorder` use `Propagation.MANDATORY`, so they run only inside the business transaction.

## 3. Data model and state

| Entity | Main fields and constraints |
|---|---|
| User | username, usernameKey (lower-cased, unique) **[P2]**, passwordHash, roles, department, managerId, active, version |
| Category | name, nameKey (lower-cased, unique), limit, active, version |
| PolicySettings | single row: receiptThreshold, windowDays, version |
| Claim | reference (unique, `EXP-000001` from a sequence), ownerId, title, purpose, status, total, version, managerApproverIds (everyone who ever manager-approved it, written with that approval), createdAt, submittedAt, department (copied at submission), financeApprovedAt |
| LineItem | claimId, expenseDate, categoryId, amount `DECIMAL(12,2)`, merchant, description |
| Receipt / ReceiptContent | lineItemId, file name, type, size; bytes in a separate lazily loaded table |
| DuplicateWarning | claimId, lineItemId, matched claim reference and item id |
| Payment | claimId (unique), reference, referenceKey (trimmed, lower-cased, unique) **[P2]**, date, amount, recordedBy |
| Notification | recipientId, claimId, claim reference, type, new status, createdAt, readAt |
| AdminGuard | single row, locked for reporting-line, role and deactivation changes |
| AuditEntry | id, actorId, username, acting role, action, UTC instant, record type and id, claimId, old and new values (JSON), comment |

Money is `BigDecimal`: greater than 0, scale at most 2, never rounded. The stored total is recalculated in the same transaction as every item change. Request DTOs have no total, status or owner fields.

```mermaid
stateDiagram-v2
  [*] --> DRAFT
  DRAFT --> SUBMITTED: submit (owner)
  DRAFT --> CANCELLED: cancel (owner)
  SUBMITTED --> DRAFT: withdraw (owner)
  SUBMITTED --> MANAGER_APPROVED: approve (manager)
  SUBMITTED --> REJECTED: reject (manager)
  SUBMITTED --> SENT_BACK: send back (manager)
  MANAGER_APPROVED --> FINANCE_APPROVED: approve (finance)
  MANAGER_APPROVED --> REJECTED: reject (finance)
  MANAGER_APPROVED --> SENT_BACK: send back (finance)
  SENT_BACK --> SUBMITTED: resubmit (owner)
  FINANCE_APPROVED --> PAID: record payment (finance)
  REJECTED --> [*]
  PAID --> [*]
  CANCELLED --> [*]
```

**Routing.** The approver is not stored on the claim; it is always the owner's current `managerId`, so SUBMITTED claims follow a reassignment. An *active approver* is an active manager holding MANAGER.

### Data flow (submission and decision)

```mermaid
flowchart LR
  R[Request] --> A{Token valid and user active}
  A -- no --> E401[401]
  A -- yes --> Z{Role allowed}
  Z -- no --> E403[403]
  Z -- yes --> B{Body and If-Match present and well formed}
  B -- no --> E400[400 or 428]
  B -- yes --> Vis{Claim visible}
  Vis -- no --> E404[404]
  Vis -- yes --> L[Lock user rows where required, then load claim]
  L --> S{State, actor rules, version}
  S -- no --> E9[409 or 403]
  S -- yes --> P{Policy rules}
  P -- violations --> E22[422, nothing changes]
  P -- ok --> T[Update status and duplicate warnings]
  T --> AU[Write audit entry]
  AU --> N[Write notifications]
  N --> C[Commit together]
  C --> OK[200 with new ETag]
```

## 4. Interfaces

All under `/api/v1`, JSON (multipart for upload), bearer token required except the token endpoint. R1 = first release, D = deferrable.

| Endpoint | Roles and object rule | Release |
|---|---|---|
| `POST /auth/token` | Anonymous; username and password | R1 |
| `GET, POST /users`; `GET, PUT /users/{id}`; `POST /users/{id}/deactivate` | ADMIN (PUT covers roles, department, manager, new password) | R1 |
| `GET /categories`; `GET /categories/{id}` (returns `ETag`) | Any authenticated user | R1 |
| `POST /categories`; `PUT /categories/{id}`; `POST /categories/{id}/deactivate`; `GET, PUT /policy` | ADMIN | D |
| `POST /claims`; `PUT /claims/{id}`; `POST, PUT, DELETE /claims/{id}/items[/{itemId}]` | EMPLOYEE owner; DRAFT or SENT_BACK | R1 |
| `POST /claims/{id}/submit` (also resubmit), `/withdraw`, `/cancel` | EMPLOYEE owner | R1 |
| `GET /claims/{id}`; `GET /claims/{id}/history` | Visibility rule | R1 |
| `GET /claims` (status filter, paging) | Visibility rule | R1 |
| `GET /claims` extra filters: employee, category, date range, amount range | Visibility rule | D |
| `POST, DELETE /claims/{id}/items/{itemId}/receipts[/{rid}]` | Owner; DRAFT or SENT_BACK | R1 |
| `GET /claims/{id}/items/{itemId}/receipts` (metadata list); `GET /claims/{id}/items/{itemId}/receipts/{rid}` | Visibility rule | R1 |
| `GET /approvals/manager` | MANAGER; SUBMITTED claims of direct reports | R1 |
| `POST /claims/{id}/manager-decision` | Assigned manager, not own | R1 |
| `GET /approvals/finance` | FINANCE; MANAGER_APPROVED claims the caller is eligible to decide | R1 |
| `POST /claims/{id}/finance-decision` | FINANCE, not own, never manager-approved this claim | R1 |
| `POST /claims/{id}/payment` | FINANCE, not own | R1 |
| `GET /notifications`; `POST /notifications/{id}/read` | Recipient only | D |
| `GET /audit` | AUDITOR | R1 |
| `GET /reports/totals?groupBy=STATUS\|CATEGORY\|DEPARTMENT\|PERIOD`; `GET /reports/approved-unpaid` | FINANCE, AUDITOR | D |

- Lists default to 20 rows; size above 100 or a reversed range returns 400 **[P3]**.
- Claim-changing calls (items, receipts, decisions and payment included) require `If-Match` with the claim version, and updates or deactivation of a user, category or policy require it with that record's version: missing is 428, stale is 409. An approver therefore cannot approve content that changed after they read it, and an admin edit cannot undo a concurrent deactivation.
- Every read and every change of a claim, user, category or policy returns its `ETag`.
- Decision body: `{decision: APPROVE|REJECT|SEND_BACK, comment}`; REJECT and SEND_BACK need a non-blank comment.
- Input limits: title 200, purpose 1000, merchant 200, description 500, comment 1000, payment reference 100, username 50, department 100, category name 50, file name 255 characters **[P4]**. Passwords are at most 72 UTF-8 bytes (the BCrypt limit); longer ones return 400.

## 5. Authentication, authorization and visibility

**Authentication.** `POST /auth/token` checks the password with BCrypt and returns an HS256 JWT expiring after a configurable 30 minutes **[P5]**. Each request verifies signature and expiry and loads the user, so deactivation and role changes apply immediately. No server sessions; CSRF protection is off because no cookies are used. Bad password and inactive account return the same 401.

**Roles.** A user may combine EMPLOYEE, MANAGER and FINANCE; ADMIN and AUDITOR are exclusive **[P6]**.

| Caller | Claims visible |
|---|---|
| Owner | All own claims |
| MANAGER | Current direct reports' claims that are not DRAFT or CANCELLED **[P7]** |
| FINANCE | All non-DRAFT claims |
| AUDITOR | All non-DRAFT claims, read only; all audit entries including drafts' **[P8]** |
| ADMIN | None |

Visibility is the union of the caller's roles. Check order: authentication (401); role (403); request body, parameters and `If-Match` presence (400 or 428, checked before any claim is loaded, so nothing is disclosed); visibility (404, so existence is not disclosed **[P9]**); state (409); actor rule (403); version (409); policy (422). State, actor and version checks are authoritative only after any row lock. Every nested id must belong to its parent in the path (item to claim, receipt to item), otherwise 404. Separate manager and finance endpoints make a Finance approval of a SUBMITTED claim an invalid transition (US-09.S2).

**Security (NFR-02).** BCrypt hashes only, never returned, logged or audited. Bean Validation on all input; JPA parameter binding. No stack traces in responses. H2 console enabled only in the `local` profile. Signing key from the environment; startup fails without it outside `local` and `test`. TLS, login rate limiting and password self-service are not required and not designed.

## 6. Transactions, concurrency, idempotency (NFR-03)

- Each business operation is one `@Transactional` method covering state, audit and notifications.
- `Claim`, `User`, `Category` and `PolicySettings` use optimistic `@Version`; item and receipt changes force a claim increment. Conflict returns 409 `CONCURRENT_MODIFICATION`.
- Submit and manager decision lock the owner's user row before reading the state they act on. Reassignment writes that row, so they are serialised against it; one employee's submissions are serialised too, so duplicate detection cannot miss a concurrent twin.
- Decisions and payment also lock the acting user's row and re-check that the user is active and holds the role, so a deactivation or demotion cannot slip in. When two user rows are locked (manager decision: owner and actor), they are locked in ascending id order. After locking, user rows and the claim are read fresh, not from the persistence context.
- Reporting-line, role and deactivation changes lock one guard row, so concurrent edits cannot create a cycle.
- Payment is protected by state check, version, unique `claimId` and unique reference. A repeat returns 409.
- All locks are in the database, not the JVM.

## 7. Behaviour details

**Submission (US-06).** All violations are returned together with item id and rule: `NO_ITEMS`, `CATEGORY_INACTIVE`, `DATE_IN_FUTURE`, `DATE_OUTSIDE_WINDOW`, `LIMIT_EXCEEDED`, `RECEIPT_REQUIRED`, `NO_ACTIVE_APPROVER`. "Today" is the UTC date **[P10]**. Valid dates run from today minus `windowDays` (default 90) to today; an amount equal to the limit is valid; a receipt is required above the threshold. Limits are checked only here. Unknown or inactive categories are also refused when an item is saved.

**Payment (US-11).** The reference is mandatory. The date must not be in the future and not before the UTC date of `financeApprovedAt` (422 otherwise). The amount is always the claim total and is not accepted from the client.

**Policy values (US-05.AC1).** Limits and window must be positive and the receipt threshold zero or greater (400 otherwise).

**Duplicates (US-07).** Match owner, date, amount, category and trimmed case-insensitive merchant, within the claim and against other claims not REJECTED or CANCELLED. Warnings are replaced at each submission. A match may be in a draft; approvers then see only its reference.

**Segregation (US-09.AC2).** A Finance user listed in `managerApproverIds` (manager-approved this claim in any submission cycle) may not make any finance decision on it (approve, reject or send back) **[P11]**. This is deliberately stricter than US-09.AC2.

**Receipts.** Bytes are stored in H2, in the same transaction as metadata and audit. Extension must be pdf, jpg, jpeg or png and the leading signature must match. Maximum 5,242,880 bytes **[P12]**; empty files refused; Tomcat's swallow size raised so oversize clients get 413. File names are stripped to a safe base name and never used as paths. Downloads use `Content-Disposition: attachment` and `nosniff`. Removing an item removes its receipts; audit keeps metadata only.

**Notifications (requirements decision 14).** Records are written in R1; only read and mark are deferrable. Recipients **[P13]**: submit/resubmit → current manager; manager approval → every user passing `FinanceEligibility`, plus the employee; any other decision, and payment → the employee; withdraw, cancel, draft edits, reassignment → none.

**Audit (NFR-04).** `AuditRecorder` writes an explicit entry for every successful claim, item, receipt, state, user, category, policy and payment change, using `persist`. The entity is `@Immutable`, its repository exposes only finders, and no endpoint changes entries. History is ordered by timestamp then id. Passwords appear only as "password changed". Seed changes are recorded as SYSTEM **[P14]**. Claim history also serves prior comments and decisions (US-10.AC2).

**Search and reports.** Date range and PERIOD (calendar month) use the submission date; department is the value copied at submission **[P15]**. Reports cover claims that are not DRAFT and were submitted at least once, so a claim cancelled before any submission is excluded; optional status filter. These are the "underlying claims" that totals reconcile with (US-14.AC2), and withdrawal keeps `submittedAt`; category totals are summed from line items. Approved-unpaid means FINANCE_APPROVED; its total covers the whole result set.

## 8. Errors, logging, configuration

**Errors.** RFC 9457 `ProblemDetail` with `code`, `correlationId` and, where relevant, `violations[]`.

| Status | Use |
|---|---|
| 400 | Malformed or invalid input |
| 401 / 403 / 404 | As in §5 |
| 409 | Invalid state, stale version, duplicate username, name or payment reference, unique-constraint or lock failure |
| 413 / 415 | Receipt too large / unsupported type |
| 422 | Policy violations |
| 428 | Missing `If-Match` |
| 500 | Generic message; detail only in logs |

**Logging.** A filter accepts a well-formed `X-Correlation-Id` (up to 64 letters, digits or hyphens) or generates one, puts it in the MDC and echoes it. Built-in structured JSON logging. Bodies, tokens, passwords, receipt names and contents, and comments are not logged.

**Configuration.** `application.yml` with `local` and `test` profiles, typed `@ConfigurationProperties`, secrets from the environment. Initial category limits, receipt threshold and window are externalized configuration, defaulting to the PRD values, which the business owner has not yet confirmed; they are loaded into the database at startup, and the live values are read from there.

**Seed data [P16].** All profiles seed the five categories and the configured policy values. Requirements decision 3 (baseline users for all five roles) applies to the `local` and `test` profiles only. `local` and `test` also seed an Admin, a Manager, an Employee reporting to them, two Finance users and an Auditor, with configured passwords. Other profiles seed one bootstrap Admin from environment variables.

## 9. Performance and scalability

**NFR-01.** Index owner, status, submission date, manager, item claim id, audit claim id. Paged projections that never load receipt bytes. Pool sized by measurement; no cache. Test: tagged JUnit load test with JDK `HttpClient` (`mvn verify -Pperf`), 10,000 claims, 100 concurrent users, assumed 80/20 read/write mix; token requests are measured against the write target and reported separately, with p95 and hardware **[P17]**.

**NFR-05.** No session state, capped lists, portable JPA queries. Each instance has its own H2 database, so real multi-instance use needs the later persistent database and a shared JWT key.

## 10. Requirement coverage

Levels: **U** unit, **I** integration (MockMvc + H2), **C** concurrency, **P** performance, **R** review.

| IDs | Components | Test |
|---|---|---|
| FR-01, US-01.AC1, AC2, S1, S2 | security, ClaimVisibility | I |
| FR-02, US-02.AC1, AC2, S1 | org, audit | U, I |
| US-02.S2 | org, approval | I, C |
| FR-03, US-05.AC1, AC2, AC3, S1 | policy, audit | U, I |
| FR-04, US-03.AC2, S2 | claim, state machine | U, I |
| FR-05, US-03.AC1, AC3, S1 | claim | U, I |
| FR-06, US-04.AC1, S1, S2 | receipt | U, I |
| US-04.AC2 | receipt, ClaimVisibility | I |
| FR-07, US-06.AC2, AC3, S2 | PolicyValidator, claim | U, I |
| US-06.AC1, S1 | claim, org, audit, notification | I |
| FR-08, US-07.AC1, AC2, S1 | duplicate detector | U, I |
| FR-09 | claim, approval | I |
| FR-10, US-08.AC1, AC2, S1, S2 | approval, state machine | U, I, C |
| US-09.AC1, AC2, S1, S2 | approval, state machine | U, I, C |
| FR-11, US-10.AC1, S1, S2 | claim, state machine | U, I, C |
| US-10.AC2 | audit history | I |
| FR-12, US-11.AC1, AC2, S1, S2 | payment | U, I, C |
| FR-13, US-12.AC1, AC2, S1 | notification | I |
| FR-14, US-13.AC1, AC2, S1 | audit | U, I |
| FR-15, US-14.AC1 | claim search, ClaimVisibility | I |
| FR-16, US-14.AC2, S1, S2 | reporting | I |
| NFR-01 | indexes, queries | P |
| NFR-02 | security, validation, errors, configuration | I |
| NFR-03 | transactions, locks, constraints | I, C |
| NFR-04 | audit | U, I |
| NFR-05 | stateless security, pagination, JPA | I, R |
| NFR-06 | package structure, errors, logging, JaCoCo | I, build gate, R |

## 11. Testing and tooling

JUnit 5 unit tests (state machine pairs, policy boundaries with a fixed `Clock`, totals, duplicates, file signatures, cycle check); `@SpringBootTest` + MockMvc integration tests (role matrix, expired and tampered tokens, upload abuse, every scenario ID); concurrency tests with real parallel transactions (including user deactivation against a user edit); negative tests for mismatched claim, item and receipt ids; tables reset between tests; tests tagged with requirement IDs. `mvn verify` runs JaCoCo and fails below 80% overall or 90% for `domain` packages. No CI proposed. `.gitignore` will need `backend/target/`.

## 12. Decisions and alternatives

| Decision | Alternative | Why not |
|---|---|---|
| Maven | Gradle | Less build scripting for one module with JaCoCo gates |
| Single module, feature packages | Microservices, multi-module | No requirement justifies it |
| Short-lived JWT + user lookup | HTTP Basic | BCrypt per request endangers NFR-01; nothing expires |
| Same | Opaque token in H2 | Adds token storage and cleanup |
| Derived approver | Stored approver, re-pointed | Bulk update that can drift |
| Optimistic claim version | Pessimistic claim lock | Misses stale client reads |
| Explicit audit calls | Envers, entity listeners | Harder to capture action, role, comment |
| Application-level audit immutability | H2 triggers | H2-specific; NFR-04 covers application operations |
| Receipts in H2 | File system | Not atomic with metadata |
| Signature check in code | Apache Tika | Large dependency for three formats |
| Schema from JPA mappings | Flyway | No migration in scope |
| Stored claim total | Sum on read | Costlier filtering and reports |
| `If-Match` header | Version in body | Awkward for DELETE and multipart |
| `ProblemDetail` | Custom envelope | Built into Spring |
| Built-in structured logging | Logback JSON encoder | Extra dependency |
| JUnit load test | Gatling, JMeter | New tool; reconsider if richer reports are needed |

## 13. Gaps and proposals (approved 2026-12-30)

| ID | Issue | Proposed resolution |
|---|---|---|
| P18 | Manager deactivated or loses MANAGER before reports are reassigned | Allow it. SUBMITTED claims wait, nobody else may decide, owner may withdraw; resubmission fails with `NO_ACTIVE_APPROVER`. Response lists affected report users. Alternative: block until reassigned |
| P19 | The only eligible Finance user is the manager-approver or the owner | No override; claim waits until Admin adds another Finance user, and cannot be withdrawn. Alternative: refuse submission |
| P20 | Cases requirements leave open | Accept as limitations: a user with no manager can never submit; a SENT_BACK claim cannot be cancelled; no user or category reactivation; a deactivated employee's claims can still be approved and paid; a manager loses sight of a former report's claims. Guard: the last active Admin cannot be deactivated or demoted |

Release-scope dependencies (no scope change): US-06 uses seeded category and policy data while US-05 is deferred; R1 includes approver queues and basic listing; if US-07 is deferred, duplicate warnings are empty; NFR-01 and NFR-05 apply in R1.

| ID | Proposal |
|---|---|
| P1 | Code lives in `backend/` in this repository |
| P2 | Usernames and payment references unique ignoring case |
| P3 | Oversize page or reversed range returns 400 |
| P4 | Text length limits in §4 |
| P5 | JWT bearer authentication, 30-minute lifetime |
| P6 | Multi-role users; ADMIN and AUDITOR exclusive; only EMPLOYEE creates claims; a manager must be active and hold MANAGER |
| P7 | Manager sees current reports' claims excluding DRAFT and CANCELLED |
| P8 | Auditor reads draft audit entries |
| P9 | 404 for claims outside visibility |
| P10 | Business dates use UTC |
| P11 | Manager/Finance segregation spans all cycles |
| P12 | 5 MB = 5,242,880 bytes; extension and content must agree |
| P13 | Notification recipients as in §7, using one Finance eligibility rule |
| P14 | Seed changes audited as SYSTEM |
| P15 | Date range and period use submission date; department copied at submission |
| P16 | Seed content and bootstrap Admin; all roles seeded only in `local` and `test` |
| P17 | Performance workload mix; login is measured |

## 14. Approval record

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: architecture-design (stage 2)
Scope/Revision: docs/architecture.md as presented in draft, including proposals P1-P20
Decision: approved — "approved"
Date: 2026-12-30
```

That approval covered revision 1; its path predates the move to `docs/work-items/`.

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: architecture-design (stage 2), revision 2
Scope/Revision: design-review findings F1-F11 and A1-A5 applied
Decision: approved — "approved and move to next stage"
Date: 2026-12-31
```

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: architecture-design (stage 2), revision 3
Scope/Revision: re-review findings N1-N7 and N9 applied, N8 accepted; checked by diff against revision 2
Decision: approved (conditional on only these fixes) — "Accept, and approve revision 3 if it contains only these fixes."
Date: 2026-12-31
```
