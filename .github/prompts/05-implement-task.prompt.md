---
description: Implement exactly one approved, dependency-ready task from the implementation plan, with per-task approval, surgical edits, focused tests, and real validation results.
mode: agent
---

# Stage 5 — Implement One Task

Precondition: `docs/impl-plan.md` is approved, and the task about to run is
dependency-ready (its listed dependencies are actually done, not just earlier in the
list). If either isn't true, stop.

1. Orchestrator identifies the next dependency-ready, unapproved-for-implementation
   task in `docs/impl-plan.md`.
2. `implementation-agent` explains that task's scope, files, tests, and risks per
   [`implementation-workflow`](../skills/implementation-workflow/SKILL.md) and
   [`code.instructions.md`](../instructions/code.instructions.md).
3. Orchestrator asks for that specific task's approval and waits.
4. On approval, `implementation-agent` edits surgically, adds focused tests, and runs
   the task's real validation commands.
5. Orchestrator updates the task's status in `docs/impl-plan.md` based on the actual
   result (not an expectation), and records the approval decision.
6. Repeat this prompt for the next dependency-ready task, or proceed to
   [`06-code-review.prompt.md`](06-code-review.prompt.md) once the human decides enough
   tasks are ready for review.

An approval for one task never carries over to the next task, even if they look
identical in scope.
