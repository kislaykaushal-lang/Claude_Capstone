---
description: Rules for writing or editing source/test code under this framework. Applies to the implementation and code-review stages.
applyTo: "**"
---

# Code Instructions

Full context: [`copilot-instructions.md`](../copilot-instructions.md) §6, §10.

## Before editing

- Inspect the existing source and tests that the approved task actually touches. Do not
  assume structure — read it.
- Identify and reuse existing helpers, patterns, and conventions instead of introducing
  parallel ones. If an existing pattern is genuinely unfit, say so explicitly rather than
  quietly diverging from it.
- Preserve unrelated behavior and any local, uncommitted edits already present in files
  you touch. Never fold unrelated changes into a ticket task's diff.

## While editing

- Make the change surgical: scoped to the approved task's stated files and purpose, not
  an opportunity to refactor nearby code.
- Keep types and interfaces explicit and correct — don't widen a type or add `any`/loose
  typing to make an error go away.
- Surface errors explicitly. Don't add a broad try/catch, a silent fallback, or a default
  value to mask a case that should fail loudly or be handled deliberately.
- Don't add a dependency, abstraction, or feature flag the approved task doesn't need.
- Add focused unit/integration tests for the behavior the task actually changes — not a
  broad test-suite rewrite.

## After editing

- Run the actual validation commands for the task (test/build/lint/type-check, as
  configured in this repository) and report exact, real results. Never report a result
  you didn't actually observe.
- Update the implementation plan's task status only after the real result is known —
  not based on an expectation of what should happen.
- If architecture needs to change because of something discovered during implementation,
  stop and raise it — don't change it silently and keep going.

## Secrets and dependencies

- Never commit credentials, tokens, or other secrets. If a diff or a file you're about
  to touch appears to already contain one, flag it before continuing instead of working
  around it.
- Adding a new dependency requires the same approval as any other implementation-task
  decision — note it explicitly in the task's scope before implementing.
