---
name: code-review
description: Use to start stage 6 of the SDLC workflow — independently review changed source/tests for correctness, validation, errors, secrets, dependencies, and test gaps, then get human acceptance of the reviewed changes.
---

# Code Review

Rulebook: `CLAUDE.md` §3, §11.

## Purpose

Give the human an independent, evidence-based check on the actual changed code before
it's accepted — catching real correctness/safety/test-coverage problems, not taste.

## Precondition

At least one task from `docs/work-items/<work-item>/impl-plan.md` has been implemented with real validation
results recorded.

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
9. Write each finding with severity, exact file/location, evidence (the real code),
   impact, and an actionable recommendation. Rank most-severe first.
10. Present findings and get explicit approval of the findings disposition (fix each,
    or explicitly accept as-is) **before** any fix is implemented.
11. Route approved fixes back through `implementation-workflow`.
12. Once findings are fixed or explicitly accepted, ask for a **separate**, explicit
    human acceptance of the reviewed changes — distinct from the findings-disposition
    approval in step 10 — and record both decisions. Write
    `docs/work-items/<work-item>/code-review-report.md`.

## Validation checklist

- [ ] Review covers exactly the changed source/tests, not unrelated code.
- [ ] Every finding has severity, location, evidence, and a recommendation.
- [ ] No finding is speculative or style-only without a documented convention backing
      it.
- [ ] Test gaps are listed explicitly, per requirement/criterion.
- [ ] Findings-disposition approval and reviewed-changes acceptance are recorded as
      two separate decisions.

## Outputs

- `docs/work-items/<work-item>/code-review-report.md`, written once both approvals above are recorded.
- Next: `verification`.
