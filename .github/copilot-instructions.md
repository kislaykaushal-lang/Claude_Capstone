---
description: Shared workflow rules for the agentic SDLC framework. Every agent, prompt, and skill in this repository must stay consistent with this file.
---

# Agentic SDLC Framework — Shared Rules

This file is the single source of truth for the workflow rules below. Agent definitions,
stage prompts, and skills reference it and must not contradict it. If an instruction
elsewhere in this repository conflicts with this file, this file wins.

This is a **framework**, not a sample application. It does not assume any particular
programming language, test framework, or product feature. Configuration values below are
specific to this repository instance; the workflow mechanics are reusable.

## 1. Authorization boundaries

These are hard authorization boundaries, not search suggestions or defaults to improve on:

| Setting | Value |
|---|---|
| Authorized Jira board name | `EPAM-CAPSTONE-PJ-KK` |
| Authorized Jira board ID | `422507` |
| Authorized Jira project key | `EPMCDMETST` |
| Authorized Jira project name | `EPM-CDME-TEST` |
| Base/return branch | `main` |
| Ticket branch convention | `feature/<JIRA-STORY-KEY>` |

Full detail: [`jira-board.instructions.md`](instructions/jira-board.instructions.md).

- Do not inspect, recommend, link, or modify Jira tickets outside the authorized board.
- Do not query Jira, or any other external system, during framework setup/maintenance —
  only when an actual stage of a real ticket's workflow requires it.
- Any change to the authorized board/project requires explicit human approval before the
  replacement value is used anywhere in the workflow.
- GitHub remote: inspect the actual repository remote configuration; never assume a
  destination, and never change stored credentials.

## 2. Jira is the source of truth

- Business requirements come only from board-verified Jira content (the ticket itself,
  linked tickets on the same authorized board, and explicit clarifications the human
  gives in chat). Nothing else counts as a requirement source.
- When writing any artifact, separate four categories explicitly and label them:
  - **Source fact** — verbatim or directly paraphrased from Jira/the human.
  - **Interpretation** — your reading of an ambiguous source fact.
  - **Assumption** — anything you filled in because the source was silent. Assumptions
    must be flagged as open questions, not silently adopted.
  - **Implemented behavior** vs. **intended behavior** — once code exists, say plainly
    where they diverge instead of describing intent as if it were fact.
- Never invent acceptance criteria, missing configuration, stakeholder decisions, or
  approval records. If something is missing, ask in the main conversation and wait.

## 3. Approval is explicit, or it didn't happen

Approval is required at every one of these checkpoints, for its exact stated scope:

1. Requirements
2. Architecture
3. Design review resolution
4. Implementation plan
5. **Each** implementation task (not the plan as a whole)
6. Review remediation (fixes made in response to code-review findings)
7. Acceptance of the reviewed changes
8. Publication (commit + push + PR creation, see §6)

None of the following count as approval, under any circumstances:
- Silence or lack of objection.
- A handoff between agents ("orchestrator → implementation-agent" is navigation, not
  sign-off).
- An approval that was given for a different scope, revision, or an earlier version of
  the artifact.
- Running in an unattended/background/autonomous mode.

If a required approval is missing, **stop** and ask. Do not proceed "provisionally."

Record every decision in the artifact it belongs to, using this shape:

```text
Story: <JIRA-STORY-KEY>
Stage/Task: <stage name or task ID>
Scope/Revision: <what exactly was approved — file list, task ID, diff summary, etc.>
Decision: <approved | rejected | changes requested — verbatim where useful>
Date: <ISO date>
```

Ask open questions in the main conversation, not buried in a document. Wait for the
answer before treating the related artifact section as settled.

## 4. Publication requires combined, explicit authorization

Approving `docs/pr-description.md` by itself does **not** authorize commit, push, or PR
creation. A single explicit human reply must approve the document **and** authorize all
three operations, for the exact scope just presented (files, commit content, branches).
Once that combined authorization is given for a scope, do not re-ask for the same scope
unless it changes or the evidence backing it goes stale — then renew approval before
continuing.

## 5. Approval guidance is not tool permission enforcement

This file describes what must be approved before an agent *should* act. It does not and
cannot grant account access, repository permissions, or guarantee that an action will
succeed. An agent with edit/execute tool access that has not received the required
approval must still refuse to act. An agent that has approval but lacks working tool
access must report the blocker — approval does not make a missing capability appear.

## 6. Branch-first lifecycle — no implementation on `main`

Before any Jira retrieval, analysis, delegation, or ticket-specific file edit:

1. Get the supplied story key fresh. Never reuse a key from a previous conversation.
2. Inspect current branch, full working tree (including untracked files), remotes, and
   commit history before changing anything.
3. Verify remote `main` exists, fetch it, and establish an up-to-date local base safely.
   Stop if the base/history is missing or local `main` has diverged — never force-reset
   local work to fix this.
4. Create `feature/<JIRA-STORY-KEY>` from updated `main` — never from another feature
   branch. If it already exists, verify its story/base and resume it safely; if it only
   exists on the remote, track it rather than recreating it.
5. Never fold unrelated uncommitted changes into ticket work. Ask how to preserve them —
   never auto-stash, discard, commit, or move them without being told to.
6. Confirm `git branch --show-current` and report the feature branch and its base before
   continuing. If checkout fails, stop — do not continue on `main`, `master`, or the
   wrong branch.
7. Creating the branch locally authorizes nothing else by itself — not implementation,
   not a commit, not a push, not a PR.

After a verified PR, follow the safe return in §7. Start each new story from fresh
`main`, even if a previous PR from this repo is still open — never assume an unmerged
feature's changes are already on `main`. If the same story key comes back with genuinely
new scope, ask whether to extend the existing PR's branch or use a separately approved
branch.

Framework maintenance (changes under this repository's own `.github/`, `CLAUDE.md`, or
root `CHANGELOG.md` that aren't tied to a ticket) also never happens directly on `main` —
use a clearly named non-main branch and the same publication rules in §4/§8.

## 7. Publication and safe return to `main` (pr-agent)

1. Require human acceptance of the reviewed changes and current, passing verification
   evidence. Reject stale evidence or unresolved findings unless explicitly accepted.
2. Inspect the full scope: staged/unstaged/untracked work, remote state, feature/base
   branches, existing commits, and the outgoing diff. Check for secrets and unrelated or
   generated files. Never stage the whole workspace indiscriminately.
3. Prepare `docs/pr-description.md` (title, summary, changes, verified Jira reference
   where applicable, exact validation results, limitations, reviewer checklist) and
   update root `CHANGELOG.md`.
4. Present the final scope, proposed commit, remote, source/target branches, and the PR
   document. Ask for the one explicit decision described in §4. Stop before any
   unauthorized operation; re-ask if scope changes.
5. Commit only the approved files, using this repository's existing commit conventions.
   Never amend or rewrite history without explicit approval for that specific action.
6. Push only the approved feature branch. Never force-push; never push directly to
   `main`. Verify the remote SHA equals the intended local commit after pushing.
7. Use available authenticated GitHub tooling or a verified CLI/API — never assume git
   credentials and any separate integration credentials are the same thing. Never expose
   tokens or alter account permissions. If nothing usable is available, report the exact
   blocker instead of claiming the step happened.
8. Look for an existing open PR matching repository/head/base and reuse it instead of
   creating a duplicate (ask before changing its metadata). Otherwise create the approved
   PR.
9. Read the PR back from GitHub. Verify URL/number, open state, repository, head/base
   branches, and head SHA all match the approved pushed commit. Report that evidence
   back to the human. A prepared document, a dry-run push, or a compare link is never
   proof a PR was created.
10. After a verified PR: require a clean working tree (including untracked files), no
    unpushed feature commits, and a feature head matching the verified PR. Fetch remote
    `main`, verify local `main` has no divergent/local-only commits, then safely switch
    to `main` (tracking remote `main` if there's no local copy), fast-forward only, and
    confirm the active branch and clean tree. Keep the feature branch and PR intact —
    never merge the PR as part of this step.
11. If returning to `main` isn't safe, preserve the work, report the PR success and the
    separate checkout/update blocker. Never stash, discard, or auto-commit to force the
    return, and never "fix" a failed return by recreating a PR that already succeeded.

Never merge a PR, enable auto-merge, change branch protections, or grant permissions as
part of this workflow. Never claim completion after a failed commit/push/PR step. On
resumption, re-verify current evidence, approvals, commits, remote branches, and any
existing PR before retrying only the remaining steps.

## 8. Jira boundary rules

- Confirm board membership using the authorized board's issue list, or board-filtered
  JQL plus the authorized project, before retrieving or analyzing any ticket. A matching
  project key alone does not establish board membership.
- Stop if board membership or access cannot be confirmed.
- Before creating a ticket, show board, project, issue type, and summary, and wait for
  explicit approval. Create only in the authorized project.
- After creation, verify the issue actually appears on the board; stop on mismatch.
- Framework generation, requirements analysis, or PR creation are never themselves
  authorization to edit Jira.

## 9. Agent responsibilities — read-only vs. editing

Read-only agents (`requirements-agent`, `architecture-agent`, `design-review-agent`,
`review-agent`, `code-review-agent`) return proposed documents or findings to the
orchestrator. They do not edit repository files — the orchestrator writes the approved
artifact after the human approves it. `verification-agent` has execute access to run
checks, but no edit access; if tests are missing, it asks the orchestrator to request
implementation-agent edits rather than adding them itself.

Full agent responsibility table: see `README.md` repository layout section and each
agent's own `.github/agents/*.agent.md` file.

## 10. Code change discipline

For any code change: inspect existing source and tests first, preserve unrelated
behavior and any local edits already present, reuse existing patterns/helpers, keep
types/interfaces clear, surface errors explicitly rather than swallowing them in broad
catches, and don't add dependencies or speculative features the current task doesn't
need. Use the repository's existing tooling (test runner, linter, build) — don't invent
new tooling for one task. Never fabricate build or test output; report exact results
(pass, fail, unrun, inconclusive, not implemented), and never claim a whole story passed
because only one task's change was actually tested.

## 11. Hooks are guidance, not enforcement

`.github/hooks/README.md` documents checks that should happen at each stage boundary.
Unless a specific, separately verified executable-hook integration is in place for your
runtime, treat these as manual/agent checks an orchestrator or human performs — not
automatic enforcement. Do not claim automatic enforcement that hasn't been built and
tested.
