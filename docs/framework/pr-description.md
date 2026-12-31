# Add audit-logged SDLC workflow, commands and subagents

## Summary

Framework maintenance (`CLAUDE.md` §6); no ticket or product code. The workflow's state is now calculated from an append-only audit log, hooks record activity and block agents that skip a stage, and there are commands, more subagents and a readable run report.

## Changes

- **State and audit:** `scripts/sdlc_state.py` (only way to change state), `sdlc_report.py`, `sdlc_errors.py`; generated `state.json`, `report.md`, `details.md`.
- **Hooks** (`.claude/settings.json`, `scripts/sdlc_hook.py`): record typed messages, agent calls and failed tool calls; on `feature/*` branches block a specialist agent whose earlier stages are not approved.
- **Error handling:** transient errors retried up to 3 times; permission and other errors never retried; secrets redacted by pattern.
- **Commands:** `/sdlc-start`, `status`, `decide`, `loop`, `errors`, `resolve`, `check`.
- **Subagents:** `test-agent`, `security-review-agent`, `error-triage-agent`, `docs-consistency-agent`.
- **Rules:** `CLAUDE.md` now lets `/sdlc-loop <task ids>`, typed by a person, approve those tasks and their fixes (at most three fix rounds). It never covers acceptance or publication.
- **Layout:** stage documents move to `docs/work-items/<work-item>/`; framework documents to `docs/framework/`; `docs/pr-description.md` is replaced by this file.
- `.gitignore` excludes `.env`, Python caches and temporary audit files.

## Validation

- `python -m unittest discover -s tests` on this change set alone: 22 tests, OK.
- Secret pattern scan of the change set: no matches.
- Used on one real work item: hooks, state tool, report, `/sdlc-loop`, `/sdlc-status`.
- **Not run:** `/sdlc-start`, `/sdlc-decide`, `/sdlc-errors`, `/sdlc-resolve`, `/sdlc-check`. No CI exists.

## Limitations

- The log cannot prove who typed an approval.
- Secret removal is pattern-based.
- Hooks need `python` and a shell with `if [ -f ... ]` (Git Bash on Windows).
- **Merging this enables hooks for everyone who opens the repository in Claude Code.**
- The ticket branch holds uncommitted copies of these files; update it from `main` with care after merging.

## Reviewer checklist

- [ ] Hook commands in `.claude/settings.json` are acceptable.
- [ ] The `/sdlc-loop` approval rule in `CLAUDE.md` §3 is acceptable.
- [ ] No ticket files, product code, `.mcp.json` or `.env` in the diff.

🤖 Generated with [Claude Code](https://claude.com/claude-code)
