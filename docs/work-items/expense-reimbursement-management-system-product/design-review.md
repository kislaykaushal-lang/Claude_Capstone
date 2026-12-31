# Expense Reimbursement Management System — Design Review

**Reviewed:** `requirements.md` and `architecture.md` revision 1, by `design-review-agent` on 2026-12-30.
**Result:** complete. Across two passes: no Critical, 3 Major (F1, N1, N2), all fixed. A third pass on revision 3 found no Critical or Major finding.

| ID | Severity | Finding | Disposition |
|---|---|---|---|
| F1 | Major | Concurrent admin edits could silently reactivate a deactivated user (NFR-03, US-01.S2) | Fix: version on User, Category, PolicySettings; `If-Match` on their updates; concurrency test |
| F2 | Minor | Ownership of nested item and receipt ids not specified | Fix: child must belong to parent, else 404 |
| F3 | Minor | Case-insensitive uniqueness and losing-request errors not designed | Fix: normalised unique columns; constraint and lock failures return 409 |
| F4 | Minor | Payment date/amount rules and US-05.AC1 had no stated behaviour | Fix: rules stated in §7 |
| F5 | Minor | Notifications could reach ineligible Finance users | Fix: one eligibility rule |
| F6 | Minor | Never-submitted cancelled claims entered reports | Fix: excluded from reports |
| F7 | Minor | Performance test excluded login, narrowing NFR-01 | Fix: login measured |
| F8 | Minor | Full user seeding only in `local`/`test`, narrower than requirements decision 3 | Accept: decision 3 applies to `local` and `test` only |
| F9 | Minor | Unconfirmed policy values fixed in the first release | Fix: initial values from configuration. Business-owner confirmation is still outstanding |
| F10 | Minor | Data-flow diagram and check order did not match the prose | Fix: diagram and order corrected |
| F11 | Minor | `claim`/`receipt` package cycle | Fix: `claim` declares `ReceiptLookup`, `receipt` implements it |
| A1 | Advisory | Manager-approver barred from every finance decision, stricter than US-09.AC2 | Accept: keep the stricter rule |
| A2 | Advisory | `ETag` responses not specified | Fix |
| A3 | Advisory | Missing length limits | Fix |
| A4 | Advisory | Deactivating an approver not serialised with their decision | Fix: lock the actor's row, ascending id order |
| A5 | Advisory | Receipt SHA-256 unused | Fix: removed |

## Disposition record

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: design-review (stage 3), findings disposition
Scope/Revision: findings F1-F11 and A1-A5 with the dispositions above
Decision: approved — "yes, accept all dispositions and update the architecture"
Date: 2026-12-31
```

The stage was recorded as approved in the audit log after the third pass.

## Re-review of revision 2 (2026-12-31)

Earlier findings hold, except that the F1 fix left categories without an `ETag`. New findings:

| ID | Severity | Finding | Disposition |
|---|---|---|---|
| N1 | Major | Approvers could not discover receipt ids (US-04.AC2, US-09) | Fixed: receipt metadata list |
| N2 | Major | No way to get a category's version | Fixed: `GET /categories/{id}` |
| N3 | Minor | 90-day window hardcoded in prose | Fixed: `windowDays` |
| N4 | Minor | No data source for past manager approvers | Fixed: `managerApproverIds`; eligibility in `claim` |
| N5 | Minor | No password length limit | Fixed: 72 bytes, else 400 |
| N6 | Advisory | Lock wording ambiguous | Fixed |
| N7 | Advisory | Reports and search scopes differ | Fixed: report scope defined |
| N8 | Advisory | Policy values unconfirmed by business owner | Accepted; still outstanding |
| N9 | Advisory | Approval record housekeeping | Fixed |

```text
Reference: Expense Reimbursement Management System – Product Requirement Document (PRD) (space ~kislay_kaushal@epam.com)
Stage/Task: design-review (stage 3), findings N1-N9 disposition
Scope/Revision: findings N1-N9 against architecture revision 2; fixes in revision 3
Decision: approved — "Accept, and approve revision 3 if it contains only these fixes."
Date: 2026-12-31
```

