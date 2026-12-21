---
description: Independently review the approved architecture against requirement coverage, resolve findings, and get human approval before implementation planning.
mode: agent
---

# Stage 3 — Independent Design Review

Precondition: `docs/architecture.md` is approved. If it isn't, stop — return to
[`02-architecture.prompt.md`](02-architecture.prompt.md).

1. Orchestrator supplies `design-review-agent` with the approved `docs/requirements.md`
   and `docs/architecture.md`.
2. `design-review-agent` returns findings per
   [`design-review`](../skills/design-review/SKILL.md): Critical/Major/Minor/Advisory,
   each with evidence, impact, and a recommendation, plus an explicit flag for any
   unresolved requirement ambiguity carried into the design.
3. Orchestrator presents findings to the human and asks how each should be resolved
   (fix architecture, fix requirements, or explicitly accept as-is).
4. If architecture changes are needed, orchestrator routes that back through
   `architecture-agent` and re-review happens on the revised document — this is not a
   silent edit.
5. Orchestrator writes `docs/design-review.md` recording the findings and their
   disposition, once the human has explicitly approved that disposition.
6. On that approval, proceed to
   [`04-implementation-plan.prompt.md`](04-implementation-plan.prompt.md).

Do not approve a design with an unresolved Critical or Major finding, or with
unresolved requirement ambiguity baked in.
