---
description: List the errors in the current work item's audit log, what blocks progress and what to do about each. Use when something failed or the workflow is blocked.
---

Run `python scripts/sdlc_state.py status`, then delegate to `error-triage-agent` with the
path of the work item's `audit/report.md`. Present the open (blocking) errors first, each
with event number, class, likely cause and next action. Fix nothing and record nothing.
