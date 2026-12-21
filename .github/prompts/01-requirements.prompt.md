---
description: Start or resume the requirements stage for an approved, branch-checked Jira story — extract testable requirements into docs/requirements.md and get human approval.
mode: agent
---

# Stage 1 — Requirements

Precondition: the branch-first lifecycle (`copilot-instructions.md` §6) and Jira board
authorization check (§8) are already complete for `<JIRA-STORY-KEY>`. If they are not,
stop and do those first — do not extract requirements on the wrong branch or an
unauthorized ticket.

1. Orchestrator supplies `requirements-agent` with the board-verified Jira content for
   `<JIRA-STORY-KEY>` and any prior human clarifications already on record.
2. `requirements-agent` returns a proposed `docs/requirements.md` per
   [`requirements.instructions.md`](../instructions/requirements.instructions.md) and
   [`requirements-analysis`](../skills/requirements-analysis/SKILL.md), plus an explicit
   open-questions list.
3. Orchestrator asks every open question in the main conversation and waits.
4. Once questions are resolved (or explicitly deferred by the human), orchestrator
   presents the final document for approval.
5. On explicit approval, orchestrator writes `docs/requirements.md` and records the
   decision per `copilot-instructions.md` §3. Proceed to
   [`02-architecture.prompt.md`](02-architecture.prompt.md).

Do not proceed to architecture on a partial approval, a deferred-question list the human
hasn't actually seen, or silence.
