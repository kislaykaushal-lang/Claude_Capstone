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

### Changed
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
