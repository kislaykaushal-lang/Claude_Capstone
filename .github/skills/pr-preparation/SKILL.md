---
name: pr-preparation
description: Prepare the PR description and changelog update, obtain combined publication approval, and execute a real, verified, open pull request with a safe return to main.
---

# PR Preparation

## Purpose

Turn accepted, verified changes into an actual, open, remotely-verified GitHub pull
request — the workflow's real completion signal — and return safely to `main`
afterward without merging anything.

## Inputs

- The accepted reviewed changes and current (not stale) verification evidence.
- The feature branch and its base (`main`), and the actual repository remote.

## Workflow

1. Inspect the full scope: staged/unstaged/untracked state, remote, branches, existing
   commits, outgoing diff. Check for secrets and unrelated/generated files. Never stage
   the whole workspace indiscriminately.
2. Write `docs/pr-description.md`: title, brief summary, changes, verified Jira
   reference where applicable, exact validation results, limitations, and a reviewer
   checklist.
3. Update root `CHANGELOG.md` under `Unreleased`, grouped `Added`/`Changed`/`Fixed`/
   `Removed` as applicable — no invented PR numbers, releases, or dates.
4. Present the final scope, proposed commit, remote, branches, and the PR document, and
   obtain the single combined approval (document + commit + push + PR creation) per
   `copilot-instructions.md` §4.
5. Commit only the approved files, using existing repository commit conventions.
6. Push only the approved feature branch; verify the remote SHA matches the local
   commit.
7. Check for an existing open PR matching repository/head/base and reuse it; otherwise
   create the approved PR via available authenticated tooling.
8. Read the PR back from GitHub: verify URL/number, open state, repository, head/base
   branches, and head SHA against the pushed commit.
9. After verification, perform the safe return to `main`: clean working tree, no
   unpushed feature commits, fetch and fast-forward `main`, confirm active branch and
   clean state — without merging the PR.

## Validation checklist

- [ ] No secret or unrelated/generated file is in the committed scope.
- [ ] The single combined publication approval was obtained before any commit/push/PR
      action.
- [ ] The remote SHA after push matches the intended local commit.
- [ ] The PR was read back from GitHub — not assumed from a successful push alone.
- [ ] The return to `main` is fast-forward only and doesn't discard any work; a blocked
      return is reported separately from PR success.

## Outputs

- `docs/pr-description.md` and the `CHANGELOG.md` update.
- The verified PR URL/number/state/branches/head-SHA, or the exact publication blocker.
