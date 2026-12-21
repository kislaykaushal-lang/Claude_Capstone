---
name: verification
description: Execute existing test/build/lint/type-check tooling, narrowest first, and report exact per-criterion outcomes honestly — never a whole-story pass from partial evidence.
---

# Verification

## Purpose

Produce an honest, evidence-backed verification report mapping acceptance criteria to
real check outcomes, distinguishing passed/failed/unrun/inconclusive/not-implemented.

## Inputs

- The accepted reviewed changes.
- The requirements/acceptance-criteria they're meant to satisfy.
- This repository's existing test/build/lint/type-check tooling (no new tooling
  introduced for this).

## Workflow

1. Identify the narrowest check(s) relevant to the accepted changes and run them first.
2. Run broader checks (full suite, build, lint) only with an actual reason to — e.g.
   the narrow check can't rule out a wider regression.
3. For each acceptance criterion in scope, record the exact command run and its real
   output, and classify the outcome: Passed, Failed, Unrun, Inconclusive, or Not
   implemented.
4. If a criterion has no test at all, report that as "Not implemented" and request an
   approved implementation-agent addition through the orchestrator — do not add it here.
5. Report missing tools (no runner configured, no CI access, etc.) as explicit blockers.
6. Roll results up honestly: do not report a whole story as verified when only some
   tasks were actually checked.

## Validation checklist

- [ ] Every acceptance criterion in scope has an explicit outcome classification.
- [ ] Every "Passed"/"Failed" outcome has the real command and output behind it.
- [ ] No result is reported that wasn't actually observed this pass.
- [ ] Missing tools/tests are reported as blockers, not silently skipped.

## Outputs

- `docs/verification-report.md` content, returned to the orchestrator.
- Explicit list of unresolved risks and missing tools/tests.
