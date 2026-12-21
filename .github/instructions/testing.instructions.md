---
description: Rules for executing and reporting verification. Applies when producing or updating docs/verification-report.md.
applyTo: "docs/verification-report.md"
---

# Testing / Verification Instructions

Full context: [`copilot-instructions.md`](../copilot-instructions.md) §10.

## What to run

- Use this repository's own existing test/build/lint/type-check tooling. Do not install
  or invent a new tool to "fill a gap" — report the gap instead.
- Run the narrowest relevant check first (the specific test(s) touching the approved
  task), then broader checks (full suite, build, lint) only when there's an actual
  reason to — e.g. the narrow check can't rule out a regression elsewhere.

## What to report

For every acceptance criterion in scope, report one of exactly these outcomes, with the
command and real output/evidence behind it:

- **Passed** — the check ran and the observed result satisfies the criterion.
- **Failed** — the check ran and did not satisfy the criterion. Include the actual
  failure output.
- **Unrun** — the check exists but wasn't executed this pass (say why).
- **Inconclusive** — the check ran but its result doesn't clearly confirm or deny the
  criterion (say why).
- **Not implemented** — no check exists yet for this criterion.

## Discipline

- Never report a result that wasn't actually observed. "Should pass" is not a result.
- Never claim a whole story's verification passed because only one task was tested —
  report coverage at the task/criterion level and roll it up honestly.
- Report missing tools (e.g. no test runner configured, no CI access) as exactly that —
  a blocker to report, not something to work around by skipping the check silently.
- If a missing test is discovered, verification-agent requests an approved
  implementation-agent edit to add it — it does not add the test itself (it has no edit
  access, by design).
