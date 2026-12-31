---
name: implementation-planning
description: Use to start stage 4 of the SDLC workflow — break approved, reviewed architecture into dependency-ordered implementation tasks in docs/work-items/<work-item>/impl-plan.md and get plan-level human approval before any production implementation.
---

# Implementation Planning

Rulebook: `CLAUDE.md` §3.

## Purpose

Produce an implementation plan precise enough that each task can be approved and
executed independently, with real dependency ordering and real validation
commands — not a vague restatement of the architecture.

## Precondition

`docs/work-items/<work-item>/design-review.md` disposition is approved. If it isn't, stop — run
`design-review` first.

## Inputs

- The approved `docs/work-items/<work-item>/requirements.md`, `docs/work-items/<work-item>/architecture.md`, and
  `docs/work-items/<work-item>/design-review.md`.

## Workflow

1. Break the architecture into the smallest tasks that are each independently
   meaningful and testable.
2. Assign each task a stable ID, a one-line purpose, and the specific files it will
   touch.
3. Map each task to the requirement/criterion IDs it addresses.
4. Determine **actual** dependencies between tasks — not just the order they're listed
   in. A task with no real dependency should be marked dependency-ready immediately.
5. For each task, list implementation steps, the focused unit/integration tests it
   needs, the exact validation command(s) if already known from the repository's
   existing tooling, blockers, and stop/rollback conditions.
6. Leave every task's implementation approval/status field unset — plan-level approval
   covers the plan's shape, not any individual task's implementation (that's a
   separate checkpoint handled by `implementation-workflow`).
7. Present the plan for approval. On explicit approval, write `docs/work-items/<work-item>/impl-plan.md` and
   record the decision.

## Validation checklist

- [ ] Every task has a stable ID, purpose, affected files, and requirement coverage.
- [ ] Dependencies reflect actual technical necessity, not just list order.
- [ ] Every task lists focused tests and, where known, exact validation commands.
- [ ] Blockers and stop/rollback conditions are stated per task, not just globally.
- [ ] No task is marked implementation-approved as part of this stage.

## Outputs

- `docs/work-items/<work-item>/impl-plan.md`, written only after plan-level explicit approval.
- A recorded decision-log entry per `CLAUDE.md` §3.
- Next: `implementation-workflow`, once per dependency-ready task.
