# Hooks — guidance, not configured here

Claude Code has a real, documented, executable hooks system (events like
`PreToolUse`, `PostToolUse`, `SessionStart`, `Stop`, etc., configured in
`.claude/settings.json` or `.claude/settings.local.json`). **This framework does not
configure any of them.** The checks below are things the orchestrator or a human
should perform manually at each stage boundary — not something currently enforced
automatically. If you want real enforcement, write an actual `.claude/settings.json`
hook against the checks below and test it; don't assume this framework already did
that for you.

## Before implementation (`implementation-planning` → `implementation-workflow`)

- Current branch is the correct `feature/<slugified-confluence-page-title>`, not `main`
  or another ticket's branch.
- `docs/requirements.md`, `docs/architecture.md`, and `docs/design-review.md` are
  approved for this exact revision — not a stale approval for an earlier draft.
- The specific task about to run has its own approval, and its listed dependencies
  are actually complete, not just earlier in the plan's task order.

## Before risky commands (any destructive or publishing action)

- Warn before any destructive git operation (force-push, hard reset, history
  rewrite) — these should never happen without explicit, scoped approval for that
  specific action.
- No credentials, tokens, or secrets appear in command arguments or in the diff about
  to be committed.
- Publication (commit + push + PR creation) has the single combined explicit
  authorization described in `CLAUDE.md` §4 — not just document approval.

## After implementation (`implementation-workflow` → `code-review`)

- The task's focused tests actually ran, and the real result (not an expectation) is
  recorded in `docs/impl-plan.md`.
- The diff contains no unexpected files (nothing outside the task's stated scope, no
  generated artifacts that shouldn't be committed).
- The change still matches the approved plan — any discovered need to deviate was
  raised, not silently implemented.

## Before PR (`verification` → `pr-preparation`)

- `docs/code-review-report.md` and `docs/verification-report.md` are current for the
  exact changes about to be published, not stale from an earlier revision.
- Every code-review finding is fixed or explicitly accepted, and the reviewed
  changes have been explicitly accepted by the human (a separate checkpoint from
  findings disposition).
- Verification results are passing or explicitly accepted with stated limitations —
  not silently skipped.
- The about-to-be-committed scope has no secrets and no unrelated/generated files.
- Publication authorization (commit + push + PR creation, combined) has actually
  been given for this exact scope.

## If you wire these up as real hooks

Name the actual event (e.g. `PreToolUse` matched to `Bash`/`Edit`), the matcher, and
the command/script you tested, in `.claude/settings.json`. Test it against a real run
of each check above before claiming parity with this guidance.
