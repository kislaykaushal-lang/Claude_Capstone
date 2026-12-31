---
name: implementation-workflow
description: Use to start stage 5 of the SDLC workflow — implement exactly one approved, dependency-ready task from the implementation plan with surgical edits, focused tests, and real validation results.
---

# Implementation Workflow

Rulebook: `CLAUDE.md` §3, §6, §11.

## Purpose

Execute one implementation-plan task safely: get its specific approval, make the
minimal correct change, test it, validate it for real, and record the real outcome.

## Precondition

`docs/work-items/<work-item>/impl-plan.md` is approved, and the task about to run is dependency-ready (its
listed dependencies are actually done, not just earlier in the task order). If either
isn't true, stop.

## Inputs

- The approved `docs/work-items/<work-item>/impl-plan.md`.
- The one task selected for this pass.

## Workflow

1. Read the existing source/tests the task will touch before writing anything.
2. State the task's scope, exact files, planned tests, and risks to the human and ask
   for that specific task's approval. Wait for it.
3. On approval, make the surgical edit — scoped to the task's stated purpose, reusing
   existing patterns/helpers, keeping types explicit, surfacing errors explicitly
   rather than swallowing them in broad catches, no speculative dependencies or
   features.
4. Add the focused unit/integration test(s) the plan specified for this task.
5. Run the task's real validation command(s) and capture the actual output.
6. Update the task's status in `docs/work-items/<work-item>/impl-plan.md` based on the actual result — never
   a predicted or expected one — and record the approval decision.
7. If something found during implementation would require an architecture change, stop
   and report it instead of changing architecture silently.
8. Repeat for the next dependency-ready task, or move to `code-review` once the human
   decides enough tasks are ready for review.

An approval for one task never carries over to the next task, even if they look
identical in scope.

## Validation checklist

- [ ] The task's specific approval was obtained before any edit.
- [ ] The diff is scoped to the task's stated files and purpose only.
- [ ] Focused tests were added for the behavior actually changed.
- [ ] The validation command was actually run, and its real output is what's reported.
- [ ] No architecture change happened without being raised first.

## Outputs

- The diff, added tests, and real validation result for this one task.
- Updated task status in `docs/work-items/<work-item>/impl-plan.md`.
- Next: `code-review` (after one or more tasks), or repeat this skill for the next
  task.
