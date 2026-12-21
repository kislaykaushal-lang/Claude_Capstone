---
name: code-review
description: Independently review exactly the changed source/tests for correctness, validation, errors, secrets, dependencies, and test gaps, with no speculative or style-only findings.
---

# Code Review

## Purpose

Give the human an independent, evidence-based check on the actual changed code before
it's accepted — catching real correctness/safety/test-coverage problems, not taste.

## Inputs

- The actual diff for the task(s) under review (not the whole repository).
- The requirements/architecture the change is meant to satisfy.

## Workflow

1. Read the actual diff in full, plus enough surrounding context to judge correctness.
2. Check correctness against the specific requirement/criterion the task addresses.
3. Check input validation and error handling — are failure modes explicit, not
   swallowed or silently defaulted.
4. Scan for secrets/credentials in the diff.
5. Check any new dependency for necessity and whether it was approved.
6. Check maintainability: reuse of existing patterns, avoidable complexity.
7. Check normal cases and relevant edge cases (including "not found"/missing-field
   cases where the domain makes them relevant).
8. Identify any requirement/criterion in scope with no corresponding test.
9. Write each finding with severity, exact location, evidence (the real code), impact,
   and an actionable recommendation. Rank most-severe first.

## Validation checklist

- [ ] Review covers exactly the changed source/tests, not unrelated code.
- [ ] Every finding has severity, location, evidence, and a recommendation.
- [ ] No finding is speculative or style-only without a documented convention backing it.
- [ ] Test gaps are listed explicitly, per requirement/criterion.

## Outputs

- Findings list (most-severe first) returned to the orchestrator.
- `docs/code-review-report.md` content, written by the orchestrator once findings
  disposition is approved and, separately, the reviewed changes are accepted.
