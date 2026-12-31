---
name: requirements-analysis
description: Use to start or resume stage 1 of the SDLC workflow — extract testable, traceable requirements from space-verified Confluence page content into docs/work-items/<work-item>/requirements.md and get human approval before architecture work starts.
---

# Requirements Analysis

Rulebook: `CLAUDE.md` §1–§3, §8.

## Purpose

Turn space-verified Confluence content for one page into a structured, numbered,
traceable `docs/work-items/<work-item>/requirements.md` a human can approve with confidence — and that
architecture work can be built on without re-deriving intent from the raw page.

## Precondition

The branch-first lifecycle (`CLAUDE.md` §6) and Confluence space authorization check
(§8) are already complete for `<CONFLUENCE PAGE TITLE>`. If they aren't, do those
first — don't extract requirements on the wrong branch or from an unauthorized page.

## Inputs

- The Confluence page's full content — space membership already confirmed per
  `CLAUDE.md` §8.
- Any pages linked from it within the same authorized space, if available.
- Any explicit human clarifications already on record for this page.

## Workflow

1. Read the page content fully before writing anything.
2. Extract each distinct requirement, preserving the page's own wording where
   unambiguous; assign a stable ID (`R1`, `R2`, …).
3. Extract each acceptance criterion under its requirement, assign a stable ID
   (`AC1.1`, …), and map it to at least one observable scenario.
4. List preconditions, dependencies, and explicitly out-of-scope items — only what the
   page or a clarification actually states, not what seems reasonable to assume.
5. For every ambiguous or unstated point, write an open question with enough context
   for a human to answer it without re-reading the page. Do not resolve it yourself.
6. Label every statement as source fact, interpretation, or assumption. An assumption
   is never a requirement — it's an open question.
7. Ask every open question in the main conversation and wait.
8. Once questions are resolved (or explicitly deferred by the human), present the final
   document for approval. On explicit approval, write `docs/work-items/<work-item>/requirements.md` and
   record the decision per `CLAUDE.md` §3.

## Validation checklist

- [ ] Every requirement has a stable ID and traces to specific page content.
- [ ] Every acceptance criterion maps to at least one observable scenario.
- [ ] No assumption is presented as a requirement — all are open questions.
- [ ] Out-of-scope items are explicitly stated, not inferred from silence.
- [ ] The human has explicitly approved this exact document revision.

## Outputs

- `docs/work-items/<work-item>/requirements.md`, written only after explicit approval.
- A recorded decision-log entry per `CLAUDE.md` §3.
- Next: `architecture-design`.
