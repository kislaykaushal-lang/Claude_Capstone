# PR: Migrate SDLC framework from Jira stories to Confluence pages

## Summary

This is a **framework-maintenance** change under `.claude/`, `CLAUDE.md`,
`README.md`, and root `CHANGELOG.md` — it is not tied to a ticket, per CLAUDE.md §6.
It migrates the agentic SDLC framework's requirements source of truth from
board-verified Jira stories to space-verified Confluence pages, and brings the
previously-stale `README.md` in line with the same change.

## Reference

Not applicable — framework maintenance, no Jira ticket or Confluence page drives this
change (CLAUDE.md §6 explicitly exempts framework maintenance from ticket
traceability).

## Changes

- `CLAUDE.md`: §1 (authorized Confluence space key replaces Jira board/project
  settings; branch convention becomes `feature/<slugified-confluence-page-title>`),
  §2 (Confluence is the source of truth), §3 (decision record references a Confluence
  page instead of a story key), §6 (branch-first lifecycle keyed off a page title,
  including re-fetch-on-resume handling since a Confluence page can be edited after
  branch creation, unlike an immutable Jira ticket), §7 (PR description references a
  Confluence page), §8 (Confluence space-membership boundary rules replace Jira board
  rules), §9 (stage table wording), §12 (documents the new `.mcp.json`, and that
  GitHub access stays on the `gh` CLI rather than an MCP server).
- `.claude/agents/requirements-agent.md`: description and workflow now source from
  Confluence content instead of Jira.
- `.claude/agents/sdlc-orchestrator.md`: description and responsibilities now reference
  a Confluence page title and space authorization instead of a Jira story key and
  board.
- `.claude/hooks-guidance.md`: branch-name reference updated to the Confluence slug
  convention.
- `.claude/skills/pr-preparation/SKILL.md`: PR description field now cites a verified
  Confluence page reference instead of Jira.
- `.claude/skills/requirements-analysis/SKILL.md`: description/workflow/validation
  checklist reworded for Confluence page content instead of Jira ticket content.
- `.mcp.json` (new): declares `jira` and `confluence` as remote HTTP-transport MCP
  servers. Connection declaration only, no credentials.
- `README.md` (this change, not in the original migration commit): brought in line
  with the above — story-key language, Jira board/project table, and branch-naming
  examples replaced with the Confluence page-title/space equivalents, since
  `CLAUDE.md` is the declared source of truth every other doc must stay consistent
  with.
- `CHANGELOG.md`: `Unreleased` section updated with this change and the new
  `.mcp.json` addition; the changelog's own format line now says
  "Confluence/Jira reference" instead of only "Jira reference".

## Verified Confluence page reference

Not applicable (see above).

## Validation results

This repository has no build, lint, or test tooling (confirmed: no `package.json`,
no CI config, no Makefile found). The change is documentation/configuration-only —
no product code or executable workflow logic is affected. Validation performed:

- Grepped the full repository for residual `Jira`/`JQL`/`story key` references after
  the edits. Remaining matches are all intentional: `.mcp.json`'s `jira` server entry,
  CLAUDE.md §12's description of that entry and of the optional ad hoc Jira MCP use,
  and this changelog's now-dual "Confluence/Jira reference" format line.
- No automated test suite exists to run; this is **not implemented behavior** vs.
  **intended behavior** divergence — it is simply out of scope for this repository.

## Limitations

- This PR only updates documentation/config for the 6 files the original migration
  commit touched, plus `README.md` and `CHANGELOG.md`. It does not touch
  `.claude/agents/*` or `.claude/skills/*` beyond the files listed above — a grep found
  no remaining Jira-specific wording in those, but a full line-by-line audit of every
  agent/skill file was not performed.
- Confluence MCP authentication has not been exercised in this session; per
  CLAUDE.md §12, that is a one-time action for whoever runs a session against this
  repo, not something this change performs.

## Reviewer checklist

- [ ] `CLAUDE.md` is internally consistent (no leftover Jira-only language outside the
      intentionally-retained `.mcp.json`/§12 mentions).
- [ ] `README.md` matches `CLAUDE.md`'s Confluence-based workflow.
- [ ] `.mcp.json` carries no credentials.
- [ ] `CHANGELOG.md` entries accurately describe the diff.
- [ ] No ticket-specific or product files are included in this diff.
