---
description: Execute real verification against the accepted reviewed changes and report exact, honest results mapped to requirement coverage.
mode: agent
---

# Stage 7 — Verification

Precondition: the reviewed changes have been explicitly accepted (stage 6, step 5).

1. Orchestrator supplies `verification-agent` with the accepted changes and the
   requirements/acceptance-criteria they're meant to satisfy.
2. `verification-agent` executes checks per
   [`verification`](../skills/verification/SKILL.md) and
   [`testing.instructions.md`](../instructions/testing.instructions.md): narrowest
   relevant check first, then justified broader checks, reporting Passed / Failed /
   Unrun / Inconclusive / Not implemented per criterion, with real command output.
3. If a required test is missing, `verification-agent` reports that gap to the
   orchestrator, which routes an approved addition back through
   [`05-implement-task.prompt.md`](05-implement-task.prompt.md) — `verification-agent`
   does not add it itself.
4. Orchestrator writes `docs/verification-report.md` once results are final for this
   pass, and reports honestly if coverage is partial (e.g. only some tasks verified so
   far).
5. On human acknowledgment of the verification results, proceed to
   [`08-create-pr.prompt.md`](08-create-pr.prompt.md).

Never report a story as verified because one task passed — report exactly what was
checked and what wasn't.
