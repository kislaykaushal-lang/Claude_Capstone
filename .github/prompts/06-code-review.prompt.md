---
description: Independently review the changed source/tests for implemented tasks, resolve findings, and get human acceptance of the reviewed changes.
mode: agent
---

# Stage 6 — Independent Code Review

Precondition: at least one task from `docs/impl-plan.md` has been implemented with real
validation results recorded.

1. Orchestrator supplies `code-review-agent` with the actual changed source/tests for
   the task(s) under review, plus the requirements/architecture they're meant to
   satisfy.
2. `code-review-agent` returns findings per
   [`code-review`](../skills/code-review/SKILL.md): correctness, validation, errors,
   secrets, dependencies, maintainability, relevant edge cases, and test gaps — each
   with severity, location, evidence, impact, recommendation.
3. Orchestrator presents findings and gets explicit approval of the findings
   disposition (fix each, or explicitly accept as-is) **before** any fix is
   implemented.
4. Approved fixes route back through
   [`05-implement-task.prompt.md`](05-implement-task.prompt.md) (edits stay with
   implementation-agent, not code-review-agent).
5. Once findings are fixed or explicitly accepted, orchestrator asks for a separate,
   explicit **human acceptance of the reviewed changes** — distinct from the
   findings-disposition approval in step 3 — and records both decisions, then writes
   `docs/code-review-report.md`.
6. Proceed to [`07-verify.prompt.md`](07-verify.prompt.md).

Do not treat "findings disposition approved" and "reviewed changes accepted" as the
same checkpoint — they are two separate approvals.
