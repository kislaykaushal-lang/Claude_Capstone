---
name: design-review
description: Independently trace requirements to architecture coverage and report severity-ranked, evidence-backed findings without approving unresolved ambiguity.
---

# Design Review

## Purpose

Give the human an independent, evidence-based check on whether the approved
architecture actually covers the approved requirements, before any implementation
planning happens.

## Inputs

- The approved `docs/requirements.md`.
- The approved `docs/architecture.md`.

## Workflow

1. Build a requirement/criterion → architecture-component trace, independently of the
   coverage map architecture-design already produced — don't just re-read its claims.
2. For every gap, contradiction, or unresolved ambiguity found, write a finding with:
   severity (Critical / Major / Minor / Advisory), the exact requirement/architecture
   evidence, the concrete impact if left unaddressed, and an actionable recommendation.
3. Explicitly check whether any requirements-stage open question was left unanswered
   and baked into the architecture anyway — flag that as its own finding.
4. Rank findings most-severe first.
5. State explicitly whether any Critical/Major finding remains — don't make the human
   scan the whole list to find out.

## Validation checklist

- [ ] Every requirement/criterion ID was actually checked against architecture, not
      just spot-checked.
- [ ] Every finding has severity, evidence, impact, and a recommendation.
- [ ] Unresolved requirements-stage ambiguity is called out explicitly if present.
- [ ] The report states plainly whether design approval can proceed as-is.

## Outputs

- Findings list (most-severe first) returned to the orchestrator.
- `docs/design-review.md` content, written by the orchestrator once the human approves
  the findings' disposition.
