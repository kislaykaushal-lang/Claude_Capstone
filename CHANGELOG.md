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
- `product_search` package (EPMCDMETST-81236 — "ShopSmart E-Commerce Product
  Discovery"): keyword search, category/brand filtering (OR within a filter type,
  AND across types), price-range validation, boolean in-stock filtering, sorting by
  price/rating (asc/desc, stable tie-break), validated pagination (default page size
  20), and a `ProductSearchService` orchestrating all of the above against a
  `ProductRepository` Protocol backed by a 26-item mock dataset. 38 tests, all
  passing; full SDLC workflow artifacts in `docs/`. (PR link to be recorded once
  opened.)
