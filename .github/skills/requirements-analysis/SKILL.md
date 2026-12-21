---
name: requirements-analysis
description: Extract testable, traceable requirements and acceptance criteria from board-verified Jira content, separating source fact from interpretation and assumption.
---

# Requirements Analysis

## Purpose

Turn board-verified Jira content for one story into a structured, numbered, traceable
`docs/requirements.md` that a human can approve with confidence — and that architecture
work can be built on without re-deriving intent from the raw ticket.

## Inputs

- The Jira story's full content (summary, description, acceptance criteria, comments
  relevant to scope) as supplied by the orchestrator — board membership already
  confirmed per [`jira-board.instructions.md`](../../instructions/jira-board.instructions.md).
- Any linked tickets on the same authorized board, if supplied.
- Any explicit human clarifications already on record for this story.

## Workflow

1. Read the ticket content fully before writing anything.
2. Extract each distinct requirement, preserving the ticket's own wording where it's
   unambiguous; assign a stable ID (`R1`, `R2`, …).
3. Extract each acceptance criterion under its requirement, assign a stable ID
   (`AC1.1`, …), and map it to at least one observable scenario.
4. List preconditions, dependencies, and explicitly out-of-scope items — only what the
   ticket or a clarification actually states, not what seems reasonable to assume.
5. For every ambiguous or unstated point, write an open question with enough context
   for a human to answer it without re-reading the ticket. Do not resolve it yourself.
6. Label every statement as source fact, interpretation, or assumption.
7. Return the full proposed document and the open-questions list to the orchestrator.

## Validation checklist

- [ ] Every requirement has a stable ID and traces to specific ticket content.
- [ ] Every acceptance criterion maps to at least one observable scenario.
- [ ] No assumption is presented as a requirement — all are open questions.
- [ ] Out-of-scope items are explicitly stated, not inferred from silence.
- [ ] Preconditions/dependencies are listed if the ticket states any.

## Outputs

- Proposed `docs/requirements.md` content (written to the repository by the orchestrator
  only after human approval).
- Open-questions list for the orchestrator to raise in the main conversation.
