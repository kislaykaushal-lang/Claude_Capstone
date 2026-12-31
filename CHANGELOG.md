# Changelog

All notable changes to this repository are recorded here. This is the single active
changelog — there is no `docs/changelog.md`.

Format: grouped under `Added`, `Changed`, `Fixed`, or `Removed` as applicable, under an
`## Unreleased` section until entries are tied to a verified PR and/or Confluence/Jira
reference.

## Unreleased

### Added
- Agentic SDLC framework scaffold, built natively for Claude Code: root `CLAUDE.md`
  as the shared rulebook, `.claude/agents/` (9 bounded-responsibility subagents),
  `.claude/skills/` (8 stage skills, invocable as `/<skill-name>`), and
  `.claude/hooks-guidance.md` (documented manual checks, not wired to executable
  hooks). No product code or ticket work is included — this is the reusable workflow
  configuration only. (PR link to be recorded once opened.)
- `.mcp.json` declaring `jira` and `confluence` as remote HTTP-transport MCP servers
  (`https://mcp.epam.com/mcp/jira`, `https://mcp.epam.com/mcp/kb`). Declares the
  connection only — no credentials; authentication happens on first actual tool use.

- Event-sourced audit log with generated `state.json` and report
  (`scripts/sdlc_state.py`), hooks that record user messages, agent calls and tool errors
  and gate specialist agents, error classification with retry and redaction, and tests.
- Advisory subagents: `security-review-agent`, `error-triage-agent`,
  `docs-consistency-agent`; and `test-agent`, which runs a task's tests.
- `/sdlc-start`, `/sdlc-status`, `/sdlc-decide`, `/sdlc-loop`, `/sdlc-errors`,
  `/sdlc-resolve` and `/sdlc-check` commands in `.claude/commands/`.
- `/sdlc-loop`: approval of named tasks covers their test and review fixes, for at most
  three fix rounds (`CLAUDE.md` §3), enforced by the state tool.
- Plain-language run report (`report.md`) with completed, in-progress and pending tasks,
  full tables in `details.md`, and a `task-done` command.
- `docs/framework/workflow-guide.md` explaining the workflow, agents and commands.
- `.gitignore` for `.env`, Python caches and temporary audit files.

- `product_search` package (EPMCDMETST-81236 — "ShopSmart E-Commerce Product
  Discovery"): keyword search, category/brand filtering (OR within a filter type,
  AND across types), price-range validation, boolean in-stock filtering, sorting by
  price/rating (asc/desc, stable tie-break), validated pagination (default page size
  20), and a `ProductSearchService` orchestrating all of the above against a
  `ProductRepository` Protocol backed by a 26-item mock dataset. 38 tests, all
  passing; full SDLC workflow artifacts in `docs/`. (PR link to be recorded once
  opened.)

- Expense reimbursement backend, tasks T1 and T2 (`backend/`): Spring Boot skeleton,
  shared error format, token sign-in, roles, seed data, append-only audit trail and log
  sanitising.

### Changed
- Stage documents moved from `docs/` to `docs/work-items/<work-item>/`; framework
  documents to `docs/framework/`.
- Migrated the SDLC framework's source of truth from Jira stories to
  space-verified Confluence pages: `CLAUDE.md` (§1 authorization boundaries, §2
  source-of-truth rules, §3 decision record format, §6 branch-first lifecycle, §7
  publication, §8 boundary rules, §9 stage-table wording, §12 MCP server notes),
  `.claude/agents/requirements-agent.md`, `.claude/agents/sdlc-orchestrator.md`,
  `.claude/hooks-guidance.md`, `.claude/skills/pr-preparation/SKILL.md`, and
  `.claude/skills/requirements-analysis/SKILL.md`. Ticket branch convention changed
  from `feature/<JIRA-STORY-KEY>` to `feature/<slugified-confluence-page-title>`.
  `README.md` updated to match. GitHub access continues to go through the `gh` CLI
  directly, not an MCP server. (PR link to be recorded once opened.)
