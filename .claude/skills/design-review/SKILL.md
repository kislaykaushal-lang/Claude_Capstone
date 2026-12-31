---
name: design-review
description: Use to start stage 3 of the SDLC workflow — independently review approved architecture against requirement coverage, resolve findings, and get human approval before implementation planning.
---

# Design Review

Rulebook: `CLAUDE.md` §2–§3.

## Purpose

Give the human an independent, evidence-based check on whether the approved
architecture actually covers the approved requirements, before any implementation
planning happens.

## Precondition

`docs/work-items/<work-item>/architecture.md` is approved. If it isn't, stop — run `architecture-design`
first.

## Inputs

- The approved `docs/work-items/<work-item>/requirements.md`.
- The approved `docs/work-items/<work-item>/architecture.md`.

## Workflow

1. Build a requirement/criterion → architecture-component trace independently — don't
   just re-read the architecture document's own coverage-map claims.
2. For every gap, contradiction, or unresolved ambiguity found, write a finding with:
   severity (Critical / Major / Minor / Advisory), the exact requirement/architecture
   evidence it's based on, the concrete impact if left unaddressed, and an actionable
   recommendation.
3. Explicitly check whether any requirements-stage open question was left unanswered
   and baked into the architecture anyway — flag that as its own finding.
4. Rank findings most-severe first and state plainly whether any Critical/Major
   finding remains.
5. Present findings to the human and ask how each should be resolved (fix
   architecture, fix requirements, or explicitly accept as-is).
6. If architecture changes are needed, route back through `architecture-design` and
   re-review the revised document — never a silent edit.
7. On explicit approval of the findings disposition, write `docs/work-items/<work-item>/design-review.md`
   recording the findings and their disposition, and record the decision.

## Validation checklist

- [ ] Every requirement/criterion ID was actually checked against architecture, not
      just spot-checked.
- [ ] Every finding has severity, evidence, impact, and a recommendation.
- [ ] Unresolved requirements-stage ambiguity is called out explicitly if present.
- [ ] No unresolved Critical or Major finding was approved as-is without the human
      explicitly accepting it.

## Outputs

- `docs/work-items/<work-item>/design-review.md`, written only after explicit approval of the disposition.
- A recorded decision-log entry per `CLAUDE.md` §3.
- Next: `implementation-planning`.
