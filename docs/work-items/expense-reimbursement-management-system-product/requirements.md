# Expense Reimbursement Management System — Requirements

**Status:** Approved on 2026-12-30 (CLAUDE.md §3, checkpoint 1). See the approval record in §13.

## 0. Document control and traceability

- **Source [source fact]:** Confluence page "Expense Reimbursement Management System – Product Requirement Document (PRD)", space `~kislay_kaushal@epam.com`, page id `3046133748`, version 4. Space membership and exact title match verified by the orchestrator per CLAUDE.md §8.
- **Other sources:** None. A "Technical Documentation" page (id 3046524625) and a "System Design" page (id 3046521918) exist in the same space but were explicitly decided (human instruction) as not needed for this stage.
- **Excluded as reference-only [source fact]:** the PRD's "JIRA Implementation Tracking" table is marked in the source itself as "reference only — not a requirement source," and PRD §4/§11 place system design/architecture/API specs out of scope. Jira keys and "System Design Component/API" content are excluded entirely from this document.
- **ID scheme [human decision]:** this document reuses the PRD's native IDs — `FR-01`…`FR-16`, `NFR-01`…`NFR-06`, `US-01`…`US-14` — as the stable requirement IDs. Acceptance criteria/scenarios nested under a story use `US-xx.ACn` / `US-xx.Sn`.
- **Release-scope decision [human decision]:** PRD §9's MoSCoW ratings govern release scope. Should/Could-rated stories (US-05, US-07, US-12, US-14, and the FRs they elaborate: FR-03, FR-08, FR-13, FR-15, FR-16) may be deferred past the first release; only Must-rated stories gate the §12 release-exit criterion.
- **Labeling legend:** `[source fact]` = verbatim/direct paraphrase of the Confluence page; `[interpretation]` = this document's reading of an ambiguous source statement; `[human decision]` = a choice the human explicitly made in chat; `[agent decision]` = an answer Claude chose because the human asked that no question stay open. Agent decisions are NOT confirmed by the human or business owner until this document is approved.

## 1. Purpose and context [source fact]

The Expense Reimbursement Management System is a Java Spring Boot backend, using an H2 in-memory database, that manages internal employee expense claims from creation through policy validation, manager approval, finance verification and recording of reimbursement. Scope is backend and QA only. Domain: Enterprise Finance / Internal Employee Expense Claims and Approvals.

Reference-only context (not requirements): Jira project key `EPMCDMETST`; source repository `https://github.com/kislaykaushal-lang/CodeMie_Capstone-`.

## 2. Scope

### 2.1 In-scope [source fact, PRD §3]
1. Authentication and role-based authorization.
2. User, reporting line, category and policy data management.
3. Claim, line item and receipt management.
4. Policy validation and duplicate detection.
5. Two-level approval (Manager, then Finance).
6. Payment recording, notification records, audit trail, search and summary reporting.
7. Automated backend testing and QA validation.

### 2.2 Out-of-scope [source fact, PRD §4] — see §10 for the full restatement.

## 3. Actors / roles [source fact, PRD §1.1]

| Role | Responsibility |
|---|---|
| Employee | Creates, submits, corrects, withdraws and tracks own claims. |
| Manager | Reviews claims of direct reports. |
| Finance | Verifies manager-approved claims, records payment and runs reports. |
| Admin | Maintains users, reporting lines, expense categories and policy values. No claim read/search access [agent decision — rationale in §9]. |
| Auditor | Read-only access to claims and audit history. |

## 4. Claim lifecycle (state machine) [source fact, PRD §1.2]

| From | Action (actor) | To |
|---|---|---|
| DRAFT | Submit (Employee) | SUBMITTED |
| SUBMITTED | Withdraw (Employee) | DRAFT |
| SUBMITTED | Approve / Reject / Send back (Manager) | MANAGER_APPROVED / REJECTED / SENT_BACK |
| MANAGER_APPROVED | Approve / Reject / Send back (Finance) | FINANCE_APPROVED / REJECTED / SENT_BACK |
| SENT_BACK | Resubmit (Employee) | SUBMITTED |
| FINANCE_APPROVED | Record payment (Finance) | PAID |
| DRAFT | Cancel (Employee) | CANCELLED |

REJECTED, PAID and CANCELLED are terminal. Any transition not listed is invalid. [source fact]

Routing is always resolved against the *current* manager assignment at the moment a claim is (re)submitted [agent decision, §9 OQ-09 rationale] — this is what makes manager-reassignment on SUBMITTED claims (§3 Admin note / US-02) sufficient without needing to retroactively touch other states.

## 5. Business objectives (context only, not independently testable) [source fact, PRD §2]
- Replace manual, email and spreadsheet based claim handling with a controlled workflow.
- Enforce expense policy automatically and consistently before approval.
- Enforce segregation of duties and reduce duplicate or fraudulent reimbursement.
- Provide a complete audit trail for every claim decision.
- Give employees and finance timely visibility of claim status and reimbursement liability.

## 6. Functional requirements catalog [source fact, PRD §6, statements verbatim]

| ID | Statement | Elaborated by [interpretation] | Release scope [human decision] |
|---|---|---|---|
| FR-01 | Authenticate every request and authorize it by role and data ownership. | US-01 | Must |
| FR-02 | Admin can create, update and deactivate users, assign roles and reporting lines. Circular or self reporting lines are rejected. | US-02 | Must |
| FR-03 | Admin can maintain categories, per-item limits, receipt threshold and submission window. Changes apply to later submissions and resubmissions only. | US-05 | Should (deferrable) |
| FR-04 | Employees can create, view, update and cancel their own claims. Each claim has a unique reference, title, business purpose and status. | US-03 | Must |
| FR-05 | Claims contain line items (date, category, amount, merchant, description). The claim total is always calculated by the backend. | US-03 | Must |
| FR-06 | Employees can attach, retrieve and remove receipts while a claim is DRAFT or SENT_BACK. Receipt access follows claim access. | US-04 | Must |
| FR-07 | Submission validates all policy rules and returns every violation together. Any violation blocks submission. | US-06 | Must |
| FR-08 | A potential duplicate (same employee, expense date, amount, category and merchant, ignoring case and surrounding spaces, in another claim not REJECTED or CANCELLED, or within the same claim) is flagged for approvers and does not block submission. | US-07 | Should (deferrable) |
| FR-09 | Submitted claims are routed to the employee's manager. Manager approval routes the claim to Finance. | US-08, US-09 | Must |
| FR-10 | Approvers can approve, reject or send back. Reject and send back require a comment. No user can approve, reject or send back their own claim. | US-08, US-09 | Must |
| FR-11 | Employees can withdraw SUBMITTED claims and correct and resubmit SENT_BACK claims. A resubmitted claim restarts at Manager review. | US-10 | Must |
| FR-12 | Finance records payment for FINANCE_APPROVED claims with payment reference and date. A claim can be paid only once. Finance cannot record payment for own claim. | US-11 | Must |
| FR-13 | Create a notification record for the relevant recipient on submission, decision and payment. | US-12 | Could (deferrable) |
| FR-14 | Record an immutable audit entry for every state change, data change to claims, and administrative change — including category/policy configuration changes under US-05 [agent decision, rationale in §9 OQ-05]. | US-13 (and US-02, US-05) | Must |
| FR-15 | Provide paginated, filtered claim search (status, employee, category, date range, amount range) limited to the caller's visibility. | US-14 | Should (deferrable) |
| FR-16 | Finance and Auditor can obtain totals by status, category, department and period, and a list of approved unpaid claims. | US-14 | Should (deferrable) |

## 7. Non-functional requirements catalog [source fact, PRD §7, statements verbatim]

| ID | Area | Statement |
|---|---|---|
| NFR-01 | Performance | With 100 concurrent users and 10,000 claims, 95% of reads complete within 500 ms and 95% of writes within 1 s, excluding receipt transfer. |
| NFR-02 | Security | Passwords are stored only as salted adaptive hashes. All input is validated. Errors expose no stack traces. Receipts, credentials and sensitive data are not logged. The H2 console is disabled outside local development. |
| NFR-03 | Reliability | State change, audit entry and notification record are committed atomically. Concurrent conflicting actions result in exactly one success. Repeated payment requests never create a second payment. |
| NFR-04 | Auditability | Audit entries hold actor, role, action, timestamp (UTC), claim or record, old and new values and comment. No application operation can modify or delete them. |
| NFR-05 | Scalability | No in-process user session state that prevents horizontal scaling. List results are paginated with a maximum page size of 100. A later move to a persistent database must not require business rule changes. |
| NFR-06 | Maintainability | Clear separation of responsibilities, externalized configuration, consistent error format, structured logs with a correlation identifier, at least 80% line coverage. |

Elaborated/tested by [interpretation, PRD §8 and §12]: NFR-01 → performance test, US-14; NFR-02 → US-01, US-04; NFR-03 → US-09, US-11; NFR-04 → US-13; NFR-05 → US-03, US-14; NFR-06 → testing/quality expectations (§12), no single story.

## 8. Detailed user stories, acceptance criteria and scenarios

### EPIC: Access Control and Organization Setup

**US-01 — Authenticate and authorize users** (Must; FR-01, NFR-02 [interpretation])
Description [source fact]: The backend verifies caller identity on every request and applies role and ownership rules. Inactive users are denied.
- US-01.AC1: Missing or invalid credentials are refused as unauthenticated.
- US-01.AC2: Authenticated users without the required role or ownership are refused without data disclosure.
- US-01.S1: Given an employee is authenticated, When they request another employee's claim, Then access is denied and no claim data is returned.
- US-01.S2: Given a deactivated user, When they authenticate with a previously valid password, Then access is refused.
- QA notes: Test a role-by-operation matrix, expired or tampered credentials, guessed claim identifiers and Auditor write attempts.

**US-02 — Manage users and reporting lines** (Must; FR-02 [interpretation])
Description [source fact]: Admin creates, updates and deactivates users, assigns roles, department and manager. Usernames are unique. Users are deactivated, never deleted. Pending (= SUBMITTED [agent decision, §9 OQ-09]) claims of a changed or deactivated manager move to the newly assigned manager.
- US-02.AC1: Only Admin can perform these changes, and each is audited.
- US-02.AC2: Duplicate usernames, self-management and circular reporting lines are rejected.
- US-02.S1: Given A manages B, When Admin sets B as A's manager, Then the change is rejected and nothing is altered.
- US-02.S2: Given B has a SUBMITTED claim, When Admin changes B's manager to C, Then only C can act as manager on that claim.
- QA notes: Test indirect cycles, inactive manager assignment, missing mandatory fields and non-Admin attempts.

### EPIC: Expense Claim Management

**US-03 — Manage draft claims and line items** (Must; FR-04, FR-05 [interpretation])
Description [source fact]: An employee creates a DRAFT claim with title and business purpose and maintains its line items. The backend generates the reference and calculates the total. Editing is allowed only in DRAFT or SENT_BACK. Cancel is allowed only in DRAFT.
- US-03.AC1: Amounts must be greater than zero with at most two decimals.
- US-03.AC2: Client-supplied totals, statuses and owners are not honoured.
- US-03.AC3: The total is recalculated after every item change.
- US-03.S1: Given a draft with items 40.10 and 20.20, When it is retrieved, Then the total is exactly 60.30.
- US-03.S2: Given a SUBMITTED claim, When its owner edits a line item, Then the change is refused as an invalid state.
- QA notes: Test zero, negative and three-decimal amounts, missing fields, over-length text, unknown category and stale concurrent updates.

**US-04 — Manage receipts** (Must; FR-06 [interpretation])
Description [source fact]: An employee attaches one or more receipts to a line item and may remove them while the claim is editable. Type is verified from file content, not only the extension.
- US-04.AC1: Only PDF, JPG and PNG up to 5 MB are accepted [PRD §5 default, adopted as stated].
- US-04.AC2: Owner, assigned manager, Finance and Auditor may retrieve receipts according to claim visibility.
- US-04.S1: Given a draft line item, When a 6 MB PDF is attached, Then it is rejected and nothing is stored.
- US-04.S2: Given an executable renamed to .pdf, When it is attached, Then it is rejected as an unsupported type.
- QA notes: Test exact 5 MB boundary, empty files, unsafe file names, removal after submission and unauthorized retrieval.
- No cap beyond the per-file 5 MB limit — no aggregate/count cap stated or required [agent decision, §9 OQ-11].

### EPIC: Expense Policy Enforcement

**US-05 — Configure categories and policy values** (Should — deferrable past first release; FR-03 [interpretation])
Description [source fact]: Admin maintains categories, per-item limits, receipt threshold and submission window. Categories in use can be deactivated but not deleted.
- US-05.AC1: Limits and window must be positive; receipt threshold must be zero or greater.
- US-05.AC2: Already submitted claims are not re-evaluated by configuration changes.
- US-05.AC3 [agent decision, §9 OQ-05/07]: Every change under this story is audited (FR-14 applies here too, matching US-02.AC1's pattern).
- US-05.S1: Given the Meals limit is 75.00, When Admin changes it to 60.00, Then later submissions use 60.00 and already submitted claims keep their state.
- QA notes: Test invalid values, duplicate category names, inactive category use and non-Admin attempts.
- Default categories and limits [PRD §5 default, adopted as stated]: Meals 75.00, Lodging 250.00, Travel 1500.00, Office Supplies 200.00, Other 100.00. This is the complete category list for this release.

**US-06 — Validate and submit claim** (Must; FR-07, FR-09 [interpretation])
Description [source fact]: On submit or resubmit, the backend checks: at least one item, active category, date not future and within the window, amount within category limit, receipt where required, and an active approver. All violations are returned together with the affected item and rule.
- US-06.AC1: A valid claim becomes SUBMITTED and is assigned to the manager.
- US-06.AC2: An invalid claim keeps its current state.
- US-06.AC3: Boundaries are inclusive: an amount equal to the limit and a date exactly 90 days old are valid. A receipt is required only when the amount exceeds 25.00.
- US-06.S1: Given a valid draft, When the owner submits it, Then it becomes SUBMITTED with an audit entry and a manager notification.
- US-06.S2: Given a draft with a 80.00 Meals item and no receipt, When it is submitted, Then both limit and receipt violations are returned and the claim stays DRAFT.
- QA notes: Test empty claim, 25.00 and 25.01, 90 and 91 days, future date, missing manager and double submission.
- Precondition: submission requires the employee to have an active, assigned approver (single-manager rule, §9 OQ-03b, adopted as stated); absent one, submission cannot validly succeed — Admin must assign one first.
- Window [PRD §5 default, adopted as stated]: 90 calendar days before submission, inclusive.

**US-07 — Flag potential duplicates** (Should — deferrable past first release; FR-08 [interpretation])
Description [source fact]: During submission, apply the FR-08 matching rule and store a warning referencing the matching item for Manager and Finance review.
- US-07.AC1: Matches are flagged and submission still succeeds.
- US-07.AC2: REJECTED and CANCELLED claims are excluded.
- US-07.S1: Given a PAID claim has a Travel item of 120.00 from merchant Acme on a date, When the same employee submits an identical item with merchant written as " acme ", Then the new claim is SUBMITTED with a duplicate warning.
- QA notes: Test near matches differing in one attribute, another employee's identical item and duplicates within one claim.

### EPIC: Approval Workflow

**US-08 — Manager review** (Must; FR-09, FR-10 [interpretation])
Description [source fact]: The assigned manager lists pending claims and approves, rejects or sends back the whole claim. Partial approval is not supported.
- US-08.AC1: Only the assigned manager can act, only on SUBMITTED claims, never on their own.
- US-08.AC2: Reject and send back require a non-blank comment.
- US-08.S1: Given a SUBMITTED claim of a direct report, When the manager approves, Then it becomes MANAGER_APPROVED.
- US-08.S2: Given the same claim, When the manager rejects without a comment, Then the action is refused and the state is unchanged.
- QA notes: Test unrelated manager, repeated decision, whitespace comment and concurrent approve versus employee withdraw.

**US-09 — Finance review** (Must; FR-09, FR-10 [interpretation])
Description [source fact]: A Finance user verifies MANAGER_APPROVED claims, including receipts and duplicate warnings, then approves, rejects or sends back.
- US-09.AC1: Finance cannot act before manager approval or on own claim.
- US-09.AC2: A user who gave the manager approval cannot also give the finance approval.
- US-09.S1: Given a MANAGER_APPROVED claim, When an eligible Finance user approves, Then it becomes FINANCE_APPROVED.
- US-09.S2: Given a SUBMITTED claim, When Finance attempts approval, Then it is refused as an invalid transition.
- QA notes: Test segregation of duties, two Finance users acting at once and missing comments.

**US-10 — Withdraw and resubmit claim** (Must; FR-11 [interpretation])
Description [source fact]: The owner withdraws a SUBMITTED claim to DRAFT, or corrects a SENT_BACK claim and resubmits. Resubmission revalidates all rules and restarts at Manager review, preserving history.
- US-10.AC1: Withdrawal is not possible after manager action.
- US-10.AC2: Prior comments and decisions remain visible.
- US-10.S1: Given a claim sent back by Finance, When the owner resubmits a valid correction, Then it becomes SUBMITTED and requires both approvals again.
- US-10.S2: Given a MANAGER_APPROVED claim, When the owner withdraws it, Then the action is refused.
- QA notes: Test resubmission after policy change, edits to REJECTED claims and non-owner withdrawal.

### EPIC: Reimbursement Processing and Notifications

**US-11 — Record reimbursement payment** (Must; FR-12 [interpretation])
Description [source fact]: Finance records payment reference and date for a FINANCE_APPROVED claim. The paid amount equals the claim total. No money is transferred by the system.
- US-11.AC1: Reference is mandatory and unique. Date is not in the future and not before finance approval date.
- US-11.AC2: A repeated or concurrent request cannot create a second payment.
- US-11.S1: Given a FINANCE_APPROVED claim, When Finance records valid payment details, Then it becomes PAID.
- US-11.S2: Given a PAID claim, When payment is recorded again, Then it is refused and the original record is unchanged.
- QA notes: Test duplicate reference across claims, own claim, wrong states, invalid dates and concurrency.
- No additional segregation of duties is required between the Finance user who gave finance approval and the one who records payment, beyond the stated "not own claim" restriction [agent decision, §9 OQ-08].

**US-12 — Record and retrieve notifications** (Could — deferrable past first release; FR-13 [interpretation])
Description [source fact]: Create in-application notification records for submission, decisions and payment. Users retrieve and mark only their own as read.
- US-12.AC1: Recipient is the next approver on submission and manager approval (all eligible Finance users), and the employee on decisions and payment.
- US-12.AC2: Failed actions create no notification.
- US-12.S1: Given a SUBMITTED claim, When the manager sends it back, Then the employee has a notification with claim reference and new status.
- QA notes: Test recipient correctness, rollback behaviour and access to another user's notifications.

### EPIC: Audit, Search and Reporting

**US-13 — Maintain and view audit trail** (Must; FR-14, NFR-04 [interpretation])
Description [source fact]: Write immutable entries as defined in NFR-04. The owner and approvers see the history of claims visible to them; Auditor sees all, including administrative changes (including category/policy config changes, §9 OQ-05).
- US-13.AC1: Every successful change produces an entry in chronological order.
- US-13.AC2: Entries cannot be updated or deleted.
- US-13.S1: Given a claim progressed from DRAFT to PAID, When an Auditor views its history, Then each transition appears once with actor and UTC time.
- QA notes: Test that audit failure rolls back the action, that sensitive values are absent and that no role can alter entries.

**US-14 — Search claims and report totals** (Should — deferrable past first release; FR-15, FR-16 [interpretation])
Description [source fact]: Provide visibility-restricted, filtered, paginated search. Finance and Auditor obtain totals by status, category, department and period, and approved unpaid claims.
- US-14.AC1: Employees see own claims, managers also see direct reports' submitted claims, Finance and Auditor see all non-draft claims. Admin sees no claims [agent decision, §9 OQ-10].
- US-14.AC2: Totals reconcile exactly with underlying claims.
- US-14.S1: Given two FINANCE_APPROVED claims of 100.00 and 50.50 and one PAID claim, When Finance requests approved unpaid claims, Then only the two are returned with total 150.50.
- US-14.S2: Given an Employee, When they request summary reports, Then access is denied.
- QA notes: Test empty results, reversed date or amount ranges, inclusive boundaries and page size above 100.

## 9. Agent decisions on open questions (pending human approval)

The items below were PRD §5 assumptions or gaps found during extraction. The human asked that no question be left open; Claude chose these answers. The human has not confirmed them individually, and PRD §5 still says its policy values need business-owner confirmation.

1. **Currency/precision** — USD, 2 decimals. PRD's own stated default; reinforced by multi-currency being explicitly out of scope (§4).
2. **Single-manager rule + Admin fallback** — adopted as stated (PRD §5); matches US-06's "active approver" precondition.
3. **Startup seed data** — mechanism required (baseline users across all 5 roles, categories, policy values); exact seed content is an implementation-stage decision, not specified in the PRD.
4. **90-day submission window** — adopted as stated, inclusive boundary per US-06.AC3.
5. **25.00 receipt threshold** — adopted as stated; boundary already unambiguous in source (exceeds = strictly greater than).
6. **Receipt types/size** — PDF/JPG/PNG, ≤5 MB, adopted as stated.
7. **Category limits + category list** — adopted as stated; the 5 listed categories are the complete list for this release.
8. **No amount-based approval shortcut** — adopted as stated; both approvals always required.
9. **(OQ-05) FR-14 covers US-05 changes** — administrative-change audit requirement is unqualified; US-05's silence read as a drafting gap, not an exclusion. Added US-05.AC3 accordingly.
10. **(OQ-08) No added approval/payment segregation** — PRD shows deliberate segregation-of-duties drafting elsewhere (Manager≠Finance approver); its silence here is read as intentional scope, not an oversight.
11. **(OQ-09) "Pending" = SUBMITTED only** — matches the only given scenario (US-02.S2); other states don't need retroactive reassignment since routing re-resolves the current manager at (re)submission time.
12. **(OQ-10) Admin has no claim visibility** — Admin's role description and US-14's visibility enumeration both omit claims/Admin respectively.
13. **(OQ-11) No aggregate receipt cap beyond per-file 5 MB** — PRD states only one limit; system is explicitly non-production/in-memory for this release.

14. **Notification records stay in the first release** — US-06.S1 (Must) and NFR-03 require a notification record to be committed with the state change, while US-12 is rated Could. Creating the records (FR-13) is therefore in the first release; only retrieving them and marking them read (US-12) may be deferred. This overrides the "Could (deferrable)" entry for FR-13 in §6.

Also resolved earlier in chat (recorded here for completeness): native PRD IDs as the stable ID scheme (§0); the two unfetched linked pages (Technical Documentation, System Design) are out of scope for this stage; MoSCoW ratings govern release-scope deferral (§0, §6).

## 10. Out-of-scope [source fact, PRD §4]
- Any UI, frontend or mobile work.
- System design, architecture and API specifications.
- Real payment execution, banking, payroll or ERP integration.
- External identity provider or HR system integration.
- Actual email or SMS delivery.
- OCR, currency conversion, multi-currency, tax calculation, travel booking, corporate card feeds and cash advances.
- Persistent production database and data migration.

Related backend constraint [source fact, PRD §11]: all data, including receipts and audit history, is lost on restart (H2 in-memory); explicitly stated as acceptable for this release only and not suitable for production record retention.

## 11. Testing and quality expectations (context for later stages) [source fact, PRD §12]
- Unit tests for policy rules, calculations and state transitions: ≥90% coverage of these, ≥80% overall.
- Integration tests against H2 for persistence, transactions, security and end-to-end claim lifecycle.
- Negative tests for every invalid state and role combination; boundary, concurrency and idempotency tests.
- Security tests for unauthorized access, input validation and file upload abuse.
- Performance test against NFR-01.
- Automated acceptance tests traceable to the `US-xx.Sn` scenarios and `FR/NFR-xx` IDs in this document.
- Test data isolated and repeatable.
- Release exit: all Must-rated stories pass and no open critical or high severity defects (§0 release-scope decision).

## 12. Preconditions and dependencies

- A claim can be validly submitted only if the submitting employee has an active, assigned approver [source fact, US-06].
- No user may approve, reject, send back, or (for Finance) record payment on their own claim [source fact, FR-10, FR-12, US-08.AC1, US-09.AC1, US-11].
- The same individual cannot provide both the manager approval and the finance approval on one claim [source fact, US-09.AC2].
- Editing/cancelling is state-restricted: edits only in DRAFT or SENT_BACK, cancel only in DRAFT, receipt attach/remove only in DRAFT or SENT_BACK [source fact, US-03, US-04, US-06].
- Finance approval can only occur after manager approval (claim must be MANAGER_APPROVED) [source fact, lifecycle table, US-09.AC1].
- Resubmission after SENT_BACK restarts the approval workflow at Manager review, not Finance [source fact, FR-11, US-10].
- Category/policy configuration changes apply only to later submissions/resubmissions, not already-submitted claims [source fact, FR-03, US-05.AC2].
- A claim can be paid only once; repeated/concurrent payment requests must not create a second payment [source fact, FR-12, NFR-03, US-11.AC2].
- Out of scope, and therefore not a dependency: real payment execution/banking/payroll/ERP integration, external IdP/HR integration, actual email/SMS delivery [source fact, PRD §4/§11].

## 13. Approval record

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com, page id 3046133748, v4)
Stage/Task: requirements-analysis (stage 1)
Scope/Revision: docs/requirements.md as presented, including all 14 agent decisions in §9
Decision: approved — "approved"
Date: 2026-12-30
```
