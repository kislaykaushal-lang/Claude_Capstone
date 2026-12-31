# Expense Reimbursement Management System — Implementation Plan

**Status:** Approved on 2026-12-31. Sources: `requirements.md`, `architecture.md` (revision 3), `design-review.md`. No task is implementation-approved; no command below has been run.

## Conventions (all tasks)

- **Paths:** `main/` = `backend/src/main/java/com/example/expense/`, `test/` = `backend/src/test/java/com/example/expense/`. R1 = first release, D = deferrable.
- **PL1:** base package `com.example.expense`.
- **PL2:** tests are `*Test` under Surefire; the load test is tagged `perf` and runs only with `-Pperf`.
- **PL3:** the JaCoCo gate (80% overall, 90% `domain`) is active from T1.
- **PL4:** `CurrentUser` and `Role` live in `common`; the history controller lives in `claim` (avoids package cycles).
- **PL5:** role rules are enforced in the security filter chain, so 403 precedes body validation.
- **Validation:** each task runs its focused command, then `mvn -f backend/pom.xml -B verify`. Tests carry `@Tag` requirement IDs.
- **Focused command:** `mvn -f backend/pom.xml -B test "-Dtest=com/example/expense/<package>/**/*Test"`.
- **Stop (every task):** an architecture change or a dependency outside architecture §1 is needed; non-trivial changes outside the listed packages; the gate passes only by excluding code or weakening a test.
- **Rollback:** undo only the current task's edits. Never `git checkout`, `reset` or `clean` over `backend/`. Per-task commits need separate authorization.

**Version pin (in T1; no version is verified yet):** read `spring-boot-starter-parent` `maven-metadata.xml` from Maven Central; take the highest release without `-M`, `-RC` or `-SNAPSHOT`; confirm support, Java 21 and Maven 3.9.11 compatibility on the Spring site; pin it and record version, source and date in `implementation-log.md`; verify with `dependency:tree` and `verify`. Pin JaCoCo the same way. Stop if renamed modules change the architecture.

## Tasks

| ID | Rel | Purpose | Depends | Packages |
|---|---|---|---|---|
| T1 | R1 | Project skeleton and common web plumbing | — | `pom.xml`, `common`, config, `.gitignore` |
| T2 | R1 | Identity, authentication, audit core | T1 | `security`, `org`, `audit`, `common` |
| T3 | R1 | User and reporting-line administration | T2 | `org` |
| T4 | R1 | Category and policy data: seed and read | T2 | `policy`, `common` |
| T5 | R1 | Draft claims, items, state machine, visibility | T2, T4 | `claim` |
| T6 | R1 | Claim listing and history | T5 | `claim`, `audit` |
| T7 | R1 | Receipts | T5 | `receipt`, `claim` |
| T8 | R1 | Submit, withdraw, validation, notification records | T5, T7 | `claim`, `notification`, `org` |
| T9 | R1 | Manager review | T3, T8 | `approval`, `claim` |
| T10 | R1 | Finance review | T9 | `approval`, `claim` |
| T11 | R1 | Payment recording | T10 | `payment` |
| T12 | R1 | Security matrix, traceability, load test | T3, T6, T7, T11 | `test/acceptance`, `test/perf` |
| T13 | D | Category and policy administration | T4, T8 | `policy` |
| T14 | D | Duplicate flagging | T8 | `claim` |
| T15 | D | Notification retrieval and mark read | T11 | `notification` |
| T16 | D | Search filters and reports | T6, T11 | `claim`, `reporting` |

### T1 — Skeleton
- **Covers:** NFR-02, NFR-05, NFR-06; F3, F10, A2.
- **Steps:** pin versions; web, validation, data-jpa, H2, test starters and JaCoCo; `ProblemDetail` with `code` and `correlationId`; correlation filter and structured logs; `Clock`, paging limits (20/100), `If-Match`/`ETag` helper; `open-in-view=false`; H2 console in `local` only; add `backend/target/` to `.gitignore`.
- **Tests:** error shape without stack trace; 400/409/428; correlation id accepted, generated or rejected; page size 101 is 400; H2 console off outside `local`.
- **Blockers:** Maven repository unreachable; chosen line lacks Java 21 support or structured logging.

### T2 — Identity and audit
- **Covers:** FR-01, FR-14, US-01.AC1, AC2, S2, US-13.AC2, NFR-02, NFR-04, NFR-05; F3, F8, A3, N5.
- **Steps:** security starters; User with version and unique `usernameKey`; BCrypt; `POST /auth/token` (HS256, 30 minutes); load user per request; startup fails without a signing key outside `local`/`test`; `@Immutable` AuditEntry, finder-only repository, `AuditRecorder`; `GET /audit`; seed all roles (two Finance) in `local`/`test`, bootstrap Admin elsewhere.
- **Tests:** missing, tampered, expired token; bad password and inactive account give the same 401; 72/73-byte password; recorder outside a transaction fails; no update or delete path.
- **Blockers:** secrets would have to be committed.

### T3 — User administration
- **Covers:** FR-02, FR-14, US-02.AC1, AC2, S1, NFR-02, NFR-03; F1, A2, A3, N5.
- **Steps:** `/users` endpoints with `ETag`/`If-Match`; role exclusivity and manager validity; AdminGuard lock; last-active-Admin guard; list affected reports on deactivation or demotion; audit changes.
- **Tests:** self and indirect cycles; duplicate username in another case; inactive manager; non-Admin 403; concurrent edit vs deactivation; concurrent reassignments.
- **Blockers:** H2 row locking behaves differently from architecture §6.

### T4 — Reference data
- **Covers:** US-06 data precondition, FR-14; F1, F3, F9, N2, N3.
- **Steps:** Category and PolicySettings with version; validated configuration defaults (five categories, 25.00, 90 days); seed all profiles; `GET /categories`, `/categories/{id}` with `ETag`.
- **Tests:** seeded values; override; invalid configuration fails startup; authentication required.
- **Note:** business-owner confirmation of the values is outstanding (N8); not blocking.

### T5 — Draft claims
- **Covers:** FR-04, FR-05, FR-14, US-01.S1, AC2, US-03.AC1–AC3, S1, US-14.AC1, NFR-03; F2, F10, F11, A2, A3, N4.
- **Steps:** state machine; Claim and LineItem; reference sequence; create, update, cancel, item CRUD, get; backend total; forced version increment; `ClaimVisibility`; `ReceiptLookup` with temporary no-op; reject unknown or inactive category; audit.
- **Tests:** every state/action pair; 40.10 + 20.20 = 60.30; bad amounts; client total/status/owner ignored; guessed or foreign ids 404; stale version; Auditor and Admin writes refused; audit failure rolls back.

### T6 — Listing and history
- **Covers:** FR-15 (status filter, paging), US-13.AC1, US-14.AC1, NFR-05.
- **Steps:** visibility query predicate; `GET /claims`; `GET /claims/{id}/history`; indexes.
- **Tests:** visibility per role and multi-role; size 101; history order; invisible claim 404.
- **Blockers:** list and `canView` cannot share one rule.

### T7 — Receipts
- **Covers:** FR-06, FR-14, US-04.AC1, AC2, S1, S2, NFR-02; F2, F11, A3, A5, N1.
- **Steps:** metadata and content tables; upload, list, download, delete with `If-Match`; extension and signature check, 5,242,880-byte limit, safe names; implement `ReceiptLookup`.
- **Tests:** limit and one byte over; 6 MB gives 413 and stores nothing (real server port); renamed executable 415; empty file; unsafe name; non-editable state; unauthorized retrieval; download headers.
- **Blockers:** container cannot return 413 as designed.

### T8 — Submission
- **Covers:** FR-07, FR-09, FR-11, FR-13, US-03.S2, US-06.AC1–AC3, S1, S2, US-12.AC1, AC2, NFR-03; A4, N3, N6.
- **Steps:** PolicyValidator returning all violations; lock owner row then read fresh; submit, resubmit, withdraw; `NotificationRecorder` to the manager; 422 with `violations[]`.
- **Tests:** empty claim; 25.00/25.01; amount at limit; 90/91 days; future date; missing or inactive approver; double submit; two violations; notification failure rolls back.

### T9 — Manager review
- **Covers:** FR-09, FR-10, US-02.S2, US-08.AC1, AC2, S1, S2, US-10.AC1, S2, US-12.AC1, S1, NFR-03; F5, A1, A4, N4.
- **Steps:** queue; decision with rows locked in ascending id order; write `managerApproverIds`; `FinanceEligibility`; notifications.
- **Tests:** unrelated manager; own claim; blank comment; repeated decision; approve vs withdraw; reassignment; deactivation vs decision; recipients.
- **Blockers:** deadlock or nondeterministic concurrency result.

### T10 — Finance review
- **Covers:** FR-09, FR-10, FR-11, US-09.AC1, AC2, S1, S2, US-10.AC2, S1, NFR-03; F5, A1, A4.
- **Steps:** eligible-only queue; decision with actor lock; `financeApprovedAt`; notifications.
- **Tests:** SUBMITTED gives 409; own claim; past manager-approver barred from all decisions; two Finance users give one success; missing comment; send-back then resubmit keeps history; no eligible user leaves claim waiting.

### T11 — Payment
- **Covers:** FR-12, FR-14, US-11.AC1, AC2, S1, S2, US-12.AC1, US-13.AC1, S1, NFR-03; F3, F4, A3, A4.
- **Steps:** Payment with unique `claimId` and `referenceKey`; endpoint with date rules, amount from claim, actor lock; audit and notify.
- **Tests:** duplicate reference in another case; own claim; wrong states; future or pre-approval date; repeat and concurrent payment; full history seen by Auditor in UTC.
- **Stop:** any path yields a second payment.

### T12 — Release hardening
- **Covers:** NFR-01, NFR-02, NFR-04, NFR-05, NFR-06, US-01.AC1, AC2; F7.
- **Steps:** role-by-operation matrix; secrets check on logs and audit; test that every R1 scenario has a tagged test; load test (10,000 claims, 100 users, 80/20, login reported, hardware recorded); NFR-05/06 review.
- **Run:** `mvn -f backend/pom.xml -B verify`, then `... verify -Pperf`.
- **Stop:** targets missed and the fix needs a design change; report numbers, do not relax targets. Re-run after any D task.

### T13 — Category and policy administration (D)
- **Covers:** FR-03, FR-14, US-05.AC1–AC3, S1; F1, F4, A3.
- **Steps:** category create, update, deactivate; `GET/PUT /policy`; `If-Match`; audit.
- **Tests:** invalid values; duplicate name; inactive category; non-Admin; concurrent edit; submitted claim unchanged.

### T14 — Duplicate flagging (D)
- **Covers:** FR-08, US-07.AC1, AC2, S1.
- **Steps:** matcher; warnings replaced per submission; shown in claim detail.
- **Tests:** case and spaces; near misses; other employee; same claim; REJECTED/CANCELLED excluded; concurrent twins.

### T15 — Notification retrieval (D)
- **Covers:** US-12.AC1, AC2, S1.
- **Steps:** `GET /notifications`; `POST /notifications/{id}/read`.
- **Tests:** own records only; another user's id 404.

### T16 — Search and reports (D)
- **Covers:** FR-15, FR-16, US-14.AC1, AC2, S1, S2; F6, N7.
- **Steps:** extra filters; totals by status, category, department, period; approved-unpaid with total.
- **Tests:** empty; reversed ranges; inclusive bounds; 150.50 case; Employee denied; reconciliation; never-submitted claim excluded.

## Dependency graph

```mermaid
flowchart LR
  T1-->T2
  T2-->T3 & T4
  T2 & T4-->T5
  T5-->T6 & T7
  T5 & T7-->T8
  T3 & T8-->T9
  T9-->T10-->T11
  T3 & T6 & T7 & T11-->T12
  T4 & T8-->T13
  T8-->T14
  T11-->T15
  T6 & T11-->T16
```

## Coverage

| Requirements | Tasks |
|---|---|
| FR-01, US-01 | T2, T5, T12 |
| FR-02, US-02 | T3, T9 |
| FR-03, US-05 | T13 (seed: T4) |
| FR-04, FR-05, US-03 | T5, T8 |
| FR-06, US-04 | T7 |
| FR-07, US-06 | T8 |
| FR-08, US-07 | T14 |
| FR-09, FR-10, US-08, US-09 | T8–T10 |
| FR-11, US-10 | T8–T10 |
| FR-12, US-11 | T11 |
| FR-13, US-12 | T8–T11, T15 |
| FR-14, US-13 | T2–T7, T11, T13 |
| FR-15, FR-16, US-14 | T5, T6, T16 |
| NFR-01 | T12 |
| NFR-02 – NFR-06 | T1–T5, T7–T12 |

Design-review fixes are listed per task above. Open business item: N8 (policy values unconfirmed). Only T1 is dependency-ready.

## Approval record

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: implementation-planning (stage 4)
Scope/Revision: this plan, including conventions PL1-PL5
Decision: approved — "APPPROVE ALL AND START THE WORK"
Date: 2026-12-31
```

Task approvals are recorded in `implementation-log.md` and the audit log.
