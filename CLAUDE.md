# CLAUDE.md

This file is the single source of truth for the agentic SDLC framework's workflow
rules, and the entry point Claude Code loads automatically every session. Every skill
in `.claude/skills/` and every subagent in `.claude/agents/` must stay consistent with
what's written here — if something elsewhere appears to conflict, this file wins and
the conflict should be reported, not silently resolved.

This is a **framework**, not a sample application. It assumes no particular
programming language, test framework, or product feature. The configuration values in
§1 are specific to this repository instance; the workflow mechanics are reusable.

## How to start or resume the workflow

Give Claude a Confluence page title:

```text
Coordinate the SDLC workflow for the Confluence page "<PAGE TITLE>".
Create or resume the feature branch before requirements work.
Wait for my approval at every checkpoint.
```

Claude should then: confirm the page title fresh (never reuse one from a prior
conversation), run the branch-first lifecycle (§6) before touching Confluence or any
ticket-specific file, confirm space authorization (§8), and work through the stages in
§9 in order, stopping for explicit approval at every checkpoint in §3.

To resume work already in progress, give the same page title again — Claude
re-checks current branch/working-tree state and existing `docs/*.md` artifacts before
continuing. It does not assume unattended progress happened, and an approval for a
different scope does not carry forward. Because a Confluence page can be edited after
a branch starts (unlike an immutable Jira ticket), also re-fetch the page and flag if
its content has materially changed since the branch was created — don't silently keep
working from a stale read.

## 1. Authorization boundaries

These are hard authorization boundaries, not search suggestions or defaults to improve
on:

| Setting | Value |
|---|---|
| Authorized Confluence space key | `~kislay_kaushal@epam.com` |
| Base/return branch | `main` |
| Ticket branch convention | `feature/<slugified-confluence-page-title>` (lowercase; runs of non-alphanumeric characters collapsed to a single hyphen; trimmed to a reasonable length, ~50 characters) |

- Do not inspect, recommend, link, or modify Confluence pages outside the authorized
  space.
- Do not query Confluence, or any other external system, during framework
  setup/maintenance — only when an actual stage of a real workflow run requires it.
- Any change to the authorized space requires explicit human approval before the
  replacement value is used anywhere in the workflow.
- GitHub remote: inspect the actual repository remote configuration; never assume a
  destination, and never change stored credentials.

Full Confluence boundary procedure: §8 below.

## 2. Confluence is the source of truth

- Business requirements come only from space-verified Confluence content (the page
  itself, pages linked from it within the same authorized space, and explicit
  clarifications the human gives in chat). Nothing else counts as a requirement
  source.
- When writing any artifact, separate four categories explicitly and label them:
  - **Source fact** — verbatim or directly paraphrased from the Confluence page/the
    human.
  - **Interpretation** — your reading of an ambiguous source fact.
  - **Assumption** — anything filled in because the source was silent. Assumptions must
    be flagged as open questions, not silently adopted.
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
8. Publication (commit + push + PR creation, see §4)

None of the following count as approval, under any circumstances: silence or lack of
objection; a handoff between agents (navigation, not sign-off); an approval given for a
different scope, revision, or an earlier version of the artifact; running in an
unattended/background/autonomous mode.

If a required approval is missing, **stop** and ask. Do not proceed "provisionally."

**Task loop.** When the human types `/sdlc-loop <task ids>`, that is explicit approval to
implement exactly the listed tasks and to fix test failures and review findings within
their scope, for at most three fix rounds each, without asking again per fix. It never
covers unlisted tasks, changes to approved documents or new dependencies, acceptance of
the reviewed changes, or publication. Only the human can invoke it.

Record every decision in the artifact it belongs to:

```text
Reference: <Confluence page title> (space ~kislay_kaushal@epam.com)
Stage/Task: <stage name or task ID>
Scope/Revision: <what exactly was approved — file list, task ID, diff summary, etc.>
Decision: <approved | rejected | changes requested — verbatim where useful>
Date: <ISO date>
```

Ask open questions in the main conversation, not buried in a document. Wait for the
answer before treating the related artifact section as settled.

## 4. Publication requires combined, explicit authorization

Approving `docs/work-items/<work-item>/pr-description.md` by itself does **not** authorize commit, push, or PR
creation. A single explicit human reply must approve the document **and** authorize all
three operations, for the exact scope just presented (files, commit content, branches).
Once that combined authorization is given for a scope, don't re-ask for the same scope
unless it changes or the evidence backing it goes stale — then renew approval before
continuing.

## 5. Approval guidance is not tool permission enforcement

This file describes what must be approved before Claude *should* act. It does not and
cannot grant account access, repository permissions, or guarantee that an action will
succeed. Having edit/execute tool access without the required approval still means
refusing to act. Having approval but lacking working tool access means reporting the
blocker — approval does not make a missing capability appear.

## 6. Branch-first lifecycle — no implementation on `main`

Before any Confluence retrieval, analysis, delegation, or ticket-specific file edit:

1. Get the supplied Confluence page title fresh. Never reuse one from a previous
   conversation.
2. Inspect current branch, full working tree (including untracked files), remotes, and
   commit history before changing anything.
3. Verify remote `main` exists, fetch it, and establish an up-to-date local base safely.
   Stop if the base/history is missing or local `main` has diverged — never force-reset
   local work to fix this.
4. Create `feature/<slugified-confluence-page-title>` from updated `main` — never from
   another feature branch. If it already exists, verify its page/base and resume it
   safely; if it only exists on the remote, track it rather than recreating it.
5. Never fold unrelated uncommitted changes into ticket work. Ask how to preserve
   them — never auto-stash, discard, commit, or move them without being told to.
6. Confirm `git branch --show-current` and report the feature branch and its base
   before continuing. If checkout fails, stop — do not continue on `main`, `master`, or
   the wrong branch.
7. Creating the branch locally authorizes nothing else by itself — not implementation,
   not a commit, not a push, not a PR.

After a verified PR, follow the safe return in §7. Start each new piece of work from
fresh `main`, even if a previous PR from this repo is still open — never assume an
unmerged feature's changes are already on `main`. If the same page title comes back,
re-fetch the page first: if its content has materially changed since the branch was
created, treat it as genuinely new scope and ask whether to extend the existing PR's
branch or use a separately approved branch.

Framework maintenance (changes under this repository's own `.claude/`, `CLAUDE.md`, or
root `CHANGELOG.md` that aren't tied to a ticket) also never happens directly on
`main` — use a clearly named non-main branch and the same publication rules in §4/§7.

## 7. Publication and safe return to `main`

1. Require human acceptance of the reviewed changes and current, passing verification
   evidence. Reject stale evidence or unresolved findings unless explicitly accepted.
2. Inspect the full scope: staged/unstaged/untracked work, remote state, feature/base
   branches, existing commits, and the outgoing diff. Check for secrets and unrelated or
   generated files. Never stage the whole workspace indiscriminately.
3. Prepare `docs/work-items/<work-item>/pr-description.md` (title, summary, changes, verified Confluence page
   reference where applicable, exact validation results, limitations, reviewer
   checklist) and update root `CHANGELOG.md`.
4. Present the final scope, proposed commit, remote, source/target branches, and the PR
   document. Ask for the one explicit decision described in §4. Stop before any
   unauthorized operation; re-ask if scope changes.
5. Commit only the approved files, using this repository's existing commit
   conventions. Never amend or rewrite history without explicit approval for that
   specific action.
6. Push only the approved feature branch. Never force-push; never push directly to
   `main`. Verify the remote SHA equals the intended local commit after pushing.
7. Use available authenticated GitHub tooling or a verified CLI/API — never assume git
   credentials and any separate integration credentials are the same thing. Never
   expose tokens or alter account permissions. If nothing usable is available, report
   the exact blocker instead of claiming the step happened.
8. Look for an existing open PR matching repository/head/base and reuse it instead of
   creating a duplicate (ask before changing its metadata). Otherwise create the
   approved PR.
9. Read the PR back from GitHub. Verify URL/number, open state, repository, head/base
   branches, and head SHA all match the approved pushed commit. Report that evidence
   back to the human. A prepared document, a dry-run push, or a compare link is never
   proof a PR was created.
10. After a verified PR: require a clean working tree (including untracked files), no
    unpushed feature commits, and a feature head matching the verified PR. Fetch
    remote `main`, verify local `main` has no divergent/local-only commits, then safely
    switch to `main` (tracking remote `main` if there's no local copy), fast-forward
    only, and confirm the active branch and clean tree. Keep the feature branch and PR
    intact — never merge the PR as part of this step.
11. If returning to `main` isn't safe, preserve the work, report the PR success and
    the separate checkout/update blocker. Never stash, discard, or auto-commit to force
    the return, and never "fix" a failed return by recreating a PR that already
    succeeded.

Never merge a PR, enable auto-merge, change branch protections, or grant permissions as
part of this workflow. Never claim completion after a failed commit/push/PR step. On
resumption, re-verify current evidence, approvals, commits, remote branches, and any
existing PR before retrying only the remaining steps.

## 8. Confluence boundary rules

- Confirm space membership by fetching the page directly and checking its actual
  space key against the authorized space (§1), before retrieving or analyzing it. A
  matching title alone does not establish space membership — titles aren't unique
  across spaces.
- Stop if space membership or access cannot be confirmed.
- Before creating or editing a Confluence page as part of this workflow, show space,
  title, and a content summary, and wait for explicit approval. Create/edit only in
  the authorized space.
- After creating or editing a page, verify it actually appears in the authorized
  space with the expected title; stop on mismatch.
- Framework generation, requirements analysis, or PR creation are never themselves
  authorization to edit Confluence.
- Changing the authorized space (§1) requires explicit human approval before the
  replacement value is used anywhere in the workflow.

## 9. Stage workflow

Each stage below is a `.claude/skills/` skill, invocable with `/<skill-name>` or
auto-invoked by Claude when its description matches what you're doing. Work through
them in order; each one's output is a precondition for the next.

| # | Skill | Produces | Precondition |
|---|---|---|---|
| 1 | `requirements-analysis` | `docs/work-items/<work-item>/requirements.md` | Branch + Confluence space check done |
| 2 | `architecture-design` | `docs/work-items/<work-item>/architecture.md` | Requirements approved |
| 3 | `design-review` | `docs/work-items/<work-item>/design-review.md` | Architecture approved |
| 4 | `implementation-planning` | `docs/work-items/<work-item>/impl-plan.md` | Design review disposition approved |
| 5 | `implementation-workflow` | one task's diff + tests (repeat per task) | Plan approved; task dependency-ready |
| 6 | `code-review` | `docs/work-items/<work-item>/code-review-report.md` | At least one task implemented |
| 7 | `verification` | `docs/work-items/<work-item>/verification-report.md` | Reviewed changes accepted |
| 8 | `pr-preparation` | verified, open PR + `CHANGELOG.md` update | Verification passing/accepted |

Read-only stages (1, 2, 3, 6's findings, 7) return proposals/findings — Claude writes
the approved `docs/*.md` artifact itself only after the human has actually approved it.
Stage 5 is the only stage that edits production source/test code in the normal
workflow. Stage 8 is the only stage that publishes.

Commands for running the workflow, one file each in `.claude/commands/`:

| Command | Does |
|---|---|
| `/sdlc-start <page title>` | start or resume from a Confluence page |
| `/sdlc-status` | current stage, blockers, next step |
| `/sdlc-decide <decision> [task] <comment>` | record your approval or change request (only you can invoke it) |
| `/sdlc-loop <task ids>` | implement, test, review and fix those tasks in the background (only you can invoke it) |
| `/sdlc-errors` | explain errors in the audit log |
| `/sdlc-resolve <event> <comment>` | clear a failure you fixed (only you can invoke it) |
| `/sdlc-check` | framework tests and document consistency |

## 10. Agent responsibilities

Full detail lives in each file under `.claude/agents/`. Summary: `requirements-agent`,
`architecture-agent`, `design-review-agent`, `review-agent`, and `code-review-agent`
are read-only — they return proposals/findings, never edit repository files.
`implementation-agent` is the only agent with normal edit access to source/tests.
`verification-agent` has execute access to run checks but no edit access — if a test is
missing, it asks for an approved `implementation-agent` edit rather than adding one
itself. `pr-agent` is the only agent that commits, pushes, or creates a PR, and only
once the combined authorization in §4 is given. `sdlc-orchestrator` owns sequencing,
branch checks, delegation, and approval recording, and does not implement, review, or
verify anything itself.

Three advisory agents support any stage, are read-only and approve nothing:
`security-review-agent` (design and code security), `error-triage-agent` (errors in the
audit log) and `docs-consistency-agent` (framework documents against this file).
`test-agent` runs one task's tests and reports pass or fail; it never edits.

## 11. Code change discipline

For any code change: inspect existing source and tests first, preserve unrelated
behavior and any local edits already present, reuse existing patterns/helpers, keep
types/interfaces clear, surface errors explicitly rather than swallowing them in broad
catches, and don't add dependencies or speculative features the current task doesn't
need. Use the repository's existing tooling (test runner, linter, build) — don't invent
new tooling for one task. Never fabricate build or test output; report exact results
(pass, fail, unrun, inconclusive, not implemented), and never claim a whole story
passed because only one task's change was actually tested.

## 12. Native Claude Code integration — what's verified

Verified against the installed Claude Code CLI (`claude --version`) at the time this
framework was built:

- **Subagents** (`.claude/agents/*.md`): plain `.md` files (not `.agent.md`),
  auto-discovered with no registration step. `name` and `description` are required
  front matter; `tools` and `model` are optional. This framework's 13 agents use this
  verified format directly.
- **Skills** (`.claude/skills/<name>/SKILL.md`): auto-discovered, invocable as `/<name>`,
  and auto-invoked when their `description` matches the task. This framework's 8 stage
  procedures are skills.
- **Commands** (`.claude/commands/<name>.md`): the `/sdlc-*` commands people type. Claude
  Code treats them much like skills.
- **Hooks**: Claude Code has a real, documented, executable hooks system
  (`PreToolUse`, `PostToolUse`, `SessionStart`, etc., configured in
  `.claude/settings.json`). This framework configures them only for the audit log and
  stage gate in §13. The checks in each skill's validation checklist remain manual.

- **Project MCP servers** (`.mcp.json`, repo root): defines `jira` and `confluence` as
  remote HTTP-transport MCP servers (`https://mcp.epam.com/mcp/jira` and
  `https://mcp.epam.com/mcp/kb`). This file only declares the connection — it carries
  no credentials. The first time a `claude` session in this repo actually calls one of
  these servers' tools, Claude Code handles authentication itself (an OAuth-style
  login flow, the same pattern used for the `gh` CLI's device-code flow in this
  project's PR history); nothing here should be assumed connected until that flow has
  actually completed once for the person running it. GitHub is intentionally **not**
  declared here — this repo's GitHub access goes through the `gh` CLI directly (see
  `pr-agent.md` / §7), not an MCP server, to avoid two separate GitHub auth paths. The
  `jira` entry remains declared for optional ad hoc use, but per §1/§2/§8 the SDLC
  workflow itself no longer sources requirements or authorization from Jira — that's
  Confluence's role now.

What is **not** verified and should not be assumed: that any given session has already
completed the Jira/Confluence MCP authentication above, or has GitHub tooling (`gh`)
installed and authenticated — both depend on actions the person running the session
takes, which this framework documents but does not perform for you. If a required tool
is missing or unauthenticated, report that blocker rather than claim the step ran.

## 13. State and audit log

Documents are grouped by work item (`<work-item>` is the branch name without `feature/`):

```text
docs/
  work-items/<work-item>/
    requirements.md, architecture.md, design-review.md, impl-plan.md,
    code-review-report.md, verification-report.md, pr-description.md
    audit/
      audit-log.json   append-only events, the only source of truth
      state.json       current state, regenerated from the log
      report.md        plain-language run report: status, progress, problems, approvals, story
      details.md       every agent run and event in full tables
  framework/           documents about the framework itself
```

Never edit anything in `audit/` by hand. `scripts/sdlc_state.py` changes state:

```text
python scripts/sdlc_state.py status
python scripts/sdlc_state.py report      # rebuild report.md and state.json
python scripts/sdlc_state.py start --title "<page title>"
python scripts/sdlc_state.py dispatch --stage <stage> [--task <id>]
python scripts/sdlc_state.py result --stage <stage> --status completed|failed [--message "<exact error>"]
python scripts/sdlc_state.py decision --stage <stage> [--task <id>] --decision approved|rejected|changes_requested --by "<name>" --comment "<their words>"
python scripts/sdlc_state.py exec --stage <stage> -- <command that is safe to repeat>
python scripts/sdlc_state.py task-done --task <id> --comment "<test and review evidence>"
python scripts/sdlc_state.py resolve --failure <event number> --by "<name>" --comment "<fix or access granted>"
python scripts/sdlc_state.py stop|resume --comment "<why>"
```

- Run `status` before resuming work; never infer the stage from memory.
- Record a `decision` only after the human actually gave it, quoting their words. The
  tool cannot verify who typed it; check it against the `user_comment` events.
- An approval goes stale when its artifact changes or an earlier stage is redone.
- Hooks (`scripts/sdlc_hook.py`) record user messages, agent calls and failed tool
  calls. On `feature/*` branches they block a specialist agent whose earlier stages are
  not approved, and block it too if the log cannot be read.
- Tests: `python -m unittest discover -s tests`.

### Error handling

| Class | Examples | Handling |
|---|---|---|
| transient | timeout, rate limit, 502/503, connection reset, agent crash | retry, at most 3 attempts, then ask the human |
| permission | 401/403, access denied, not logged in | never retry; say which access is needed; wait for `resolve` |
| other | bad input, validation, missing file | never retry; fix the cause; record `resolve` |

Every error goes to the audit log with its class and appears in the Errors section of
`report.md`. Failed agents and `exec` commands block the work item until cleared. Other
tool errors and refused commands are recorded but do not block. Secrets are redacted
before logging, on a best-effort pattern match. If the log itself cannot be written, the
hook writes to `audit/hook-errors.log`.
