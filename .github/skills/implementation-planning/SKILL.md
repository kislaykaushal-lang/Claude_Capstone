---
name: implementation-planning
description: Break approved, reviewed architecture into dependency-ordered, independently approvable implementation tasks with real test and validation detail.
---

# Implementation Planning

## Purpose

Produce an implementation plan precise enough that each task can be approved and
executed independently, with real dependency ordering and real validation commands —
not a vague restatement of the architecture.

## Inputs

- The approved `docs/requirements.md`, `docs/architecture.md`, and
  `docs/design-review.md` (findings disposition already approved).

## Workflow

1. Break the architecture into the smallest tasks that are each independently
   meaningful and testable.
2. Assign each task a stable ID, a one-line purpose, and the specific files it will
   touch.
3. Map each task to the requirement/criterion IDs it addresses.
4. Determine **actual** dependencies between tasks — not just the order they're listed
   in. A task with no real dependency should be marked dependency-ready immediately.
5. For each task, list implementation steps, the focused unit/integration tests it
   needs, the exact validation command(s) if they're already known from the
   repository's existing tooling, blockers, and stop/rollback conditions.
6. Leave every task's approval/status field unset — planning approval covers the plan's
   shape, not any individual task's implementation (that's a separate checkpoint).

## Validation checklist

- [ ] Every task has a stable ID, purpose, affected files, and requirement coverage.
- [ ] Dependencies reflect actual technical necessity, not just list order.
- [ ] Every task lists focused tests and, where known, exact validation commands.
- [ ] Blockers and stop/rollback conditions are stated per task, not just globally.

## Outputs

- Proposed `docs/impl-plan.md` content, written by the orchestrator after plan-level
  human approval.
