---
description: Produce the dependency-ordered implementation plan from approved, reviewed architecture, and get plan-level human approval before any production implementation.
mode: agent
---

# Stage 4 — Implementation Plan

Precondition: `docs/design-review.md` disposition is approved. If it isn't, stop —
return to [`03-design-review.prompt.md`](03-design-review.prompt.md).

1. Orchestrator supplies `implementation-agent` with approved
   `docs/requirements.md`, `docs/architecture.md`, and `docs/design-review.md`.
2. `implementation-agent` returns a proposed `docs/impl-plan.md` per
   [`implementation-planning`](../skills/implementation-planning/SKILL.md): stable task
   IDs, purpose, affected files, requirement/criterion coverage, actual dependencies,
   implementation steps, focused tests, exact validation commands where known, blockers,
   and stop/rollback conditions per task.
3. Orchestrator presents the plan for approval. Approval here covers the plan's shape
   and task breakdown — it does **not** pre-approve any individual task's
   implementation (that's a separate checkpoint per task, stage 5).
4. On explicit approval, orchestrator writes `docs/impl-plan.md` and records the
   decision. Proceed to [`05-implement-task.prompt.md`](05-implement-task.prompt.md) for
   the first dependency-ready task.

Do not start production implementation before this plan-level approval exists.
