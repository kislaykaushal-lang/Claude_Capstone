---
name: implementation-workflow
description: Implement exactly one approved, dependency-ready task at a time with surgical edits, focused tests, and real validation results recorded honestly.
---

# Implementation Workflow

## Purpose

Execute one implementation-plan task safely: get its specific approval, make the
minimal correct change, test it, validate it for real, and record the real outcome.

## Inputs

- The approved `docs/impl-plan.md`.
- The one task selected for this pass, confirmed dependency-ready.
- [`code.instructions.md`](../../instructions/code.instructions.md).

## Workflow

1. Read the existing source/tests the task will touch before writing anything.
2. State the task's scope, exact files, planned tests, and risks to the orchestrator
   for human approval. Wait for it.
3. On approval, make the surgical edit — scoped to the task's stated purpose, reusing
   existing patterns/helpers, keeping types explicit, surfacing errors explicitly.
4. Add the focused unit/integration test(s) the plan specified for this task.
5. Run the task's real validation command(s) and capture the actual output.
6. Report the actual result back to the orchestrator for the task's status update —
   never a predicted or expected result.
7. If something found during implementation would require an architecture change, stop
   and report it instead of changing architecture silently.

## Validation checklist

- [ ] The task's specific approval was obtained before any edit.
- [ ] The diff is scoped to the task's stated files and purpose only.
- [ ] Focused tests were added for the behavior actually changed.
- [ ] The validation command was actually run, and its real output is what's reported.
- [ ] No architecture change happened without being raised first.

## Outputs

- The diff, the added tests, and the real validation result for this one task, returned
  to the orchestrator for the task-status update in `docs/impl-plan.md`.
