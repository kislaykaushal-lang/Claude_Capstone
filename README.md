# Agentic SDLC Framework

This repository hosts a reusable, repository-local framework for running a
Confluence-backed software delivery lifecycle (SDLC) through coordinated AI agents,
with a human approval checkpoint at every stage. It is a **framework**, not a sample
application — there is no product code here, only the configuration, subagents, and
skills that drive the workflow for whatever Confluence page you point it at.

It is built natively for **Claude Code**: `CLAUDE.md` is the shared rulebook (loaded
automatically every session), `.claude/agents/` holds the subagents, and
`.claude/skills/` holds the stage-by-stage workflow, each invocable as `/<skill-name>`.

The workflow coordinates a single Confluence-sourced requirement through: requirements extraction,
architecture design, an independent design review, implementation planning, approved
task-by-task implementation, independent code review, verification, and a verified,
open GitHub pull request — never a description file or a compare link standing in for
one.

## Why this exists

Agentic coding tools can move fast, which is exactly why unreviewed speed is risky for
real delivery work. This framework is built around one rule: **nothing moves forward
without an explicit human approval**, and nothing is reported as done unless it is
backed by real evidence (an actual test run, an actual pushed commit, an actual PR the
tool read back from GitHub). See `CLAUDE.md` for the full rule set — it is the shared
source of truth for every subagent and skill in this repository, and Claude Code loads
it automatically every session.

## Platform and activation

This framework targets **Claude Code** directly, using its native project-level
configuration:

- `.claude/agents/*.md` — subagents, auto-discovered with no registration step.
- `.claude/skills/*/SKILL.md` — the stage workflow, auto-discovered, invocable as
  `/<skill-name>` or auto-invoked by Claude when a skill's description matches what
  you're doing.

Both formats were verified against the installed Claude Code CLI version before this
framework was built (see `CLAUDE.md` §12 for exactly what was verified and what
wasn't — in particular, Confluence/Jira MCP authentication and GitHub CLI (`gh`)
access depend on your own setup and are not something this framework installs or
assumes).

## How to start or resume the workflow

Open a chat with your agentic coding tool in this repository and give it a Confluence
page title:

```text
Coordinate the SDLC workflow for the Confluence page "<PAGE TITLE>".
Create or resume the feature branch before requirements work.
Wait for my approval at every checkpoint.
```

The orchestrator will:
1. Confirm the supplied page title fresh and inspect the repository's
   branch/remote/working-tree state before touching anything.
2. Create or safely resume `feature/<slugified-confluence-page-title>` from an
   up-to-date `main`.
3. Confirm the page belongs to the authorized Confluence space before retrieving or
   analyzing it.
4. Walk the stages below, stopping for your explicit approval at each checkpoint.

To resume work already in progress, give the same page title again — the orchestrator
re-checks current branch state, existing artifacts, and prior approvals before
continuing; it does not assume unattended progress happened while you were away. Since
a Confluence page can be edited after the branch starts (unlike an immutable Jira
ticket), it also re-fetches the page and flags if the content has materially changed.

## Approval checkpoints

Approval is required at: requirements, architecture, design review, implementation plan,
**each** implementation task, review remediation, acceptance of reviewed changes, and
publication. Silence, an agent handoff, an approval for a different scope, and
unattended/background execution never count as approval. Approving the PR document does
not by itself authorize commit/push/PR creation — one explicit reply must approve the
document **and** authorize all three operations together before any of them run.

## Branch lifecycle

- Base/return branch: `main`.
- Feature branches: `feature/<slugified-confluence-page-title>`, created from an
  up-to-date `main`.
- No ticket implementation, and no framework maintenance, happens directly on `main`.
- After a verified PR is created, the orchestrator safely returns to an up-to-date
  `main` (fast-forward only) without merging the PR or discarding any work. The next
  piece of work always starts from fresh `main`, even if a prior PR is still open.
- Unrelated uncommitted work already in the tree is never auto-stashed, committed, or
  discarded — you'll be asked how to preserve it before ticket work proceeds.

## Repository layout

```text
README.md                   This file.
CHANGELOG.md                Root changelog (Unreleased + released sections).
CLAUDE.md                   Shared rulebook and Claude Code entry point — loaded
                             automatically every session.
.claude/
  agents/*.md                Thirteen bounded-responsibility subagent definitions.
  commands/*.md              The /sdlc-* commands you type.
  skills/*/SKILL.md          Eight stage skills (requirements-analysis through
                              pr-preparation): purpose, precondition, inputs,
                              workflow, validation checklist, outputs.
  hooks-guidance.md           Manual/agent checks that the hooks do not enforce.
  settings.json               Hooks for the audit log and the stage gate.
scripts/                     State machine, audit log hook and error classification.
tests/                       Tests for the scripts.
docs/
  work-items/<work-item>/    Stage documents for one work item, plus audit/.
  framework/                 Documents about the framework itself.
```

State, audit log and error handling are described in `CLAUDE.md` section 13. Check
where a work item stands with `python scripts/sdlc_state.py status`.

## Root changelog

`CHANGELOG.md` at the repository root is the single active change log, kept under an
`Unreleased` section until entries are tied to a verified PR/Confluence reference.
There is no competing `docs/changelog.md` — do not create one.

## Outcome of a completed run

A completed ticket run ends with an **actual, open, verified GitHub pull request**:
read back from GitHub by number/URL, state, head/base branches, and head SHA matching
the approved pushed commit — not a prepared description file, a dry-run push, or a
compare URL. Housekeeping (returning to `main`) happens after that verification, and is
reported separately from publication success if it hits a problem.

## Configuration

This instance of the framework is authorized for:

| Setting | Value |
|---|---|
| Authorized Confluence space key | `~kislay_kaushal@epam.com` |
| Base/return branch | `main` |
| Ticket branch convention | `feature/<slugified-confluence-page-title>` |

Any change to the authorized space must be explicitly approved before the framework
uses the replacement. See `CLAUDE.md` §1 and §8.
