---
description: Start or resume the SDLC workflow from a Confluence page title - branch, space check, fetch the page and orchestrate the stages.
argument-hint: "<Confluence page title>"
disable-model-invocation: true
---

Coordinate the SDLC workflow for the Confluence page "$ARGUMENTS", following `CLAUDE.md`
and the responsibilities in `.claude/agents/sdlc-orchestrator.md`.

If no title was given, ask for it and stop.

1. Run the branch-first lifecycle (§6). Then run `python scripts/sdlc_state.py status`; if
   the log is empty, run `start --title "$ARGUMENTS"`.
2. Fetch the page from the authorized space only (§1, §8). Use a connected Confluence MCP
   tool. If none is connected, use the REST API with the credentials in `.env`; never print
   or log the token.
3. Require an exact title match and the right space key. If several pages are similar,
   list them and ask which one.
4. Continue from the stage that `status` reports, using that stage's skill. Stop at every
   approval checkpoint.
