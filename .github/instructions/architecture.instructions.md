---
description: Rules for designing and documenting architecture from approved requirements. Applies when producing or updating docs/architecture.md.
applyTo: "docs/architecture.md"
---

# Architecture Instructions

Full context: [`copilot-instructions.md`](../copilot-instructions.md) §2–§3.

## Inputs

- The **approved** `docs/requirements.md` — not a draft, not an earlier revision.
- The existing repository's actual patterns, conventions, and dependencies. Read real
  source before proposing anything; do not propose a pattern the repository doesn't
  already use without calling that out as a deliberate, flagged deviation.

## Structure of `docs/architecture.md`

1. **Requirement coverage map** — every requirement/acceptance-criterion ID from
   `docs/requirements.md` mapped to the component(s) that satisfy it. A requirement with
   no mapped component is a gap to report, not to silently leave out.
2. **Responsibilities before details** — state what each component is responsible for
   before describing its internals.
3. **State and data** — what state exists, where it lives, how it flows between
   components. Include a Mermaid data-flow diagram.
4. **Interfaces** — contracts between components, and with anything external.
5. **Components** — a Mermaid component diagram, plus prose for each component's
   responsibility, interface, and dependencies.
6. **Configuration** — any new or changed configuration surface.
7. **Errors** — expected failure modes and how each is surfaced or handled.
8. **Security / privacy** — only if the requirements touch it; state plainly if they
   don't, rather than adding speculative controls.
9. **Reliability / observability** — only to the extent the requirements call for it.
10. **Testing approach** — what level each requirement needs tested at (unit,
    integration, etc.) and why.
11. **Alternatives considered** — at least one meaningful alternative per non-trivial
    decision, with the actual trade-off that ruled it out.
12. **Decision log** — same format as `copilot-instructions.md` §3.

## Discipline

- No speculative infrastructure, abstraction, or scaling design the requirements don't
  call for. A requirement that needs a single endpoint does not need a plugin system.
- Every design choice should trace back to a requirement ID or an explicit, stated
  repository convention — not personal preference.
- Architecture does not get rewritten silently in response to design-review findings;
  rewrites go back through the approval flow in `copilot-instructions.md` §3, the same
  as the original design.

## Approval

Implementation planning does not start until a human has explicitly approved this exact
architecture revision, after design-review findings (if any) are resolved or explicitly
accepted.
