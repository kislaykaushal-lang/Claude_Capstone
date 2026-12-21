---
description: Prepare the PR document and changelog update, obtain the single combined publication approval, and execute a real, verified, open GitHub pull request, then safely return to main.
mode: agent
---

# Stage 8 — Publication

Precondition: current, passing (or explicitly accepted) verification evidence exists
for the changes about to be published.

1. Orchestrator supplies `pr-agent` with the accepted changes, current verification
   evidence, and the feature/base branches in scope.
2. `pr-agent` inspects the full scope (staged/unstaged/untracked, remote, branches,
   existing commits, outgoing diff), checks for secrets/unrelated files, and prepares
   `docs/pr-description.md` plus the root `CHANGELOG.md` update, per
   [`pr-preparation`](../skills/pr-preparation/SKILL.md) and
   `copilot-instructions.md` §7.
3. Orchestrator presents the final scope, proposed commit, remote, branches, and PR
   document, and asks for the **single explicit decision** that approves the document
   **and** authorizes commit, push, and PR creation together, per `copilot-instructions.md`
   §4. Stop before any operation not covered by that exact authorization.
4. `pr-agent` commits the approved files, pushes only the approved feature branch,
   verifies the remote SHA, creates or reuses the PR via available tooling, and reads
   the PR back from GitHub to confirm URL/number/state/branches/head-SHA.
5. `pr-agent` reports the verified PR evidence — not a prepared document, dry-run push,
   or compare link — as the completion of this story.
6. `pr-agent` performs the safe return to `main` (rulebook §7 step 10), or reports a
   blocked return as a separate issue from the PR's success (step 11).

This stage's deliverable is the verified, open pull request itself. A prepared
`docs/pr-description.md` alone is not a completed story.
