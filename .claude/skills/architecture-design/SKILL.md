---
name: architecture-design
description: Use to start stage 2 of the SDLC workflow — design minimal, requirement-traced architecture from approved requirements into docs/work-items/<work-item>/architecture.md and get human approval before the independent design review.
---

# Architecture Design

Rulebook: `CLAUDE.md` §2–§3.

## Purpose

Turn approved requirements into a concrete, minimal architecture a human can approve
and that an independent design review can meaningfully assess — without inventing
infrastructure the requirements don't call for.

## Precondition

`docs/work-items/<work-item>/requirements.md` is approved (recorded per `CLAUDE.md` §3). If it isn't, stop —
run `requirements-analysis` first.

## Inputs

- The approved `docs/work-items/<work-item>/requirements.md`.
- The actual repository's existing source structure, dependencies, and conventions
  (read directly, not assumed).

## Workflow

1. Read the approved requirements in full and build the coverage map first — every
   requirement/criterion ID that will need a component.
2. Survey the existing repository for patterns that already solve similar problems;
   prefer reusing them over introducing new ones.
3. Define component responsibilities before internals — what each one owns, not yet
   how.
4. Define state, data flow, and a Mermaid data-flow diagram.
5. Define interfaces/contracts between components and with anything external.
6. Define a Mermaid component diagram.
7. Cover configuration, error flows, and — only where the requirements actually call
   for them — security/privacy and reliability/observability.
8. Define the testing approach per requirement (what level, and why).
9. For each non-trivial decision, note at least one real alternative and why it was
   not chosen.
10. Flag any requirement with no mapped component, and any deliberate deviation from
    an existing repository convention, and ask any open question.
11. On explicit approval, write `docs/work-items/<work-item>/architecture.md` and record the decision.

## Validation checklist

- [ ] Every requirement/criterion ID maps to a component, or is flagged as a gap the
      human has explicitly accepted.
- [ ] Both diagrams (data flow, components) are present and match the prose.
- [ ] No component or infrastructure exists that doesn't trace to a requirement or a
      stated existing-convention reason.
- [ ] At least one alternative is recorded per non-trivial decision.
- [ ] Security/privacy and reliability/observability sections are either populated for
      a real reason or explicitly state they don't apply.

## Outputs

- `docs/work-items/<work-item>/architecture.md`, written only after explicit approval.
- A recorded decision-log entry per `CLAUDE.md` §3.
- Next: `design-review`.
