---
description: Design architecture from the approved requirements document and get human approval before the independent design review.
mode: agent
---

# Stage 2 — Architecture

Precondition: `docs/requirements.md` is approved (recorded per `copilot-instructions.md`
§3). If it isn't, stop — return to
[`01-requirements.prompt.md`](01-requirements.prompt.md).

1. Orchestrator supplies `architecture-agent` with the approved `docs/requirements.md`
   and the actual repository's existing patterns/dependencies relevant to the story.
2. `architecture-agent` returns a proposed `docs/architecture.md` per
   [`architecture.instructions.md`](../instructions/architecture.instructions.md) and
   [`architecture-design`](../skills/architecture-design/SKILL.md): requirement
   coverage map, responsibilities, state/data flow and component Mermaid diagrams,
   interfaces, configuration, errors, and testing approach, plus at least one
   alternative per non-trivial decision.
3. Orchestrator reports any requirement with no mapped component and any flagged
   deviation from existing repository convention, and asks any open question.
4. On explicit approval, orchestrator writes `docs/architecture.md` and records the
   decision. Proceed to [`03-design-review.prompt.md`](03-design-review.prompt.md).

Do not proceed to design review on an architecture document with unresolved coverage
gaps the human hasn't explicitly accepted.
