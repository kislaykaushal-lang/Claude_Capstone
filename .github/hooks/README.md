# Hooks — guidance, not executable enforcement

**Nothing in this directory is an executable hook.** There is no hook runner, event
subscription, or configuration wired up anywhere in this repository. These are the
checks an orchestrator (or a human) should perform manually at each stage boundary. If
your environment has a verified, separately built executable-hook integration — for
example, confirmed native Claude Code hook support — and you want these checks enforced
automatically, that integration must be designed and tested explicitly against your
actual runtime; do not assume it exists because this file describes the checks.

## Before implementation (stage 4 → 5)

- Current branch is the correct `feature/<JIRA-STORY-KEY>`, not `main`/`master`/another
  ticket's branch.
- `docs/requirements.md`, `docs/architecture.md`, and `docs/design-review.md` are
  approved for this exact revision — not a stale approval for an earlier draft.
- The specific task about to run has its own approval, and its listed dependencies are
  actually complete, not just earlier in the plan's task order.

## Before risky commands (any destructive or publishing action)

- Warn before any destructive git operation (force-push, hard reset, history rewrite) —
  these should never happen without explicit, scoped approval for that specific action.
- No credentials, tokens, or secrets appear in command arguments or in the diff about to
  be committed.
- Publication (commit + push + PR creation) has the single combined explicit
  authorization described in `copilot-instructions.md` §4 — not just document approval.

## After implementation (stage 5 → 6)

- The task's focused tests actually ran, and the real result (not an expectation) is
  recorded in `docs/impl-plan.md`.
- The diff contains no unexpected files (nothing outside the task's stated scope, no
  generated artifacts that shouldn't be committed).
- The change still matches the approved plan — any discovered need to deviate was
  raised, not silently implemented.

## Before PR (stage 7 → 8)

- `docs/code-review-report.md` and `docs/verification-report.md` are current for the
  exact changes about to be published, not stale from an earlier revision.
- Every code-review finding is fixed or explicitly accepted, and the reviewed changes
  have been explicitly accepted by the human (a separate checkpoint from findings
  disposition).
- Verification results are passing or explicitly accepted with stated limitations — not
  silently skipped.
- The about-to-be-committed scope has no secrets and no unrelated/generated files.
- Publication authorization (commit + push + PR creation, combined) has actually been
  given for this exact scope.

## If you build real hooks later

Name the actual event, runner, and configuration mechanism you verified for your
environment, and test it against a real run of each check above before claiming parity
with this guidance. Don't install hook dependencies, add hook config files, or claim
"hooks enabled" in any artifact just to appear complete.
