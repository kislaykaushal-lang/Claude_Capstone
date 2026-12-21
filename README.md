# Agentic SDLC Framework

This repository hosts a reusable, repository-local framework for running a Jira-backed
software delivery lifecycle (SDLC) through coordinated AI agents, with a human approval
checkpoint at every stage. It is a **framework**, not a sample application — there is no
product code here, only the configuration, instructions, prompts, and skills that drive
the workflow for whatever ticket you point it at.

The workflow coordinates a single Jira story through: requirements extraction,
architecture design, an independent design review, implementation planning, approved
task-by-task implementation, independent code review, verification, and a verified,
open GitHub pull request — never a description file or a compare link standing in for
one.

## Why this exists

Agentic coding tools can move fast, which is exactly why unreviewed speed is risky for
real delivery work. This framework is built around one rule: **nothing moves forward
without an explicit human approval**, and nothing is reported as done unless it is
backed by real evidence (an actual test run, an actual pushed commit, an actual PR the
tool read back from GitHub). See `.github/copilot-instructions.md` for the full rule
set — it is the shared source of truth for every agent, prompt, and skill in this repo.

## Platform and activation

This framework's primary configuration target is **VS Code Copilot**, using the
`.github/agents/`, `.github/instructions/`, `.github/prompts/`, and `.github/skills/`
structure Copilot recognizes natively.

**Claude Code does not automatically load Copilot's `.agent.md`, `.prompt.md`, or
`instructions` files.** If you are driving this framework from Claude Code, start from
the root `CLAUDE.md`, which points at `.github/copilot-instructions.md` as the shared
rulebook and explains how Claude should read the Copilot-format files manually.
Whether any native Claude Code subagent definitions under `.claude/agents/` are active
depends on the installed Claude Code version — `CLAUDE.md` states plainly whether that
integration is verified or unverified for your install. Do not assume activation beyond
what `CLAUDE.md` states.

## How to start or resume the workflow

Open a chat with your agentic coding tool in this repository and give it a story key:

```text
Coordinate the SDLC workflow for <JIRA-STORY-KEY>.
Create or resume the ticket branch before requirements work.
Wait for my approval at every checkpoint.
```

The orchestrator will:
1. Confirm the supplied story key and inspect the repository's branch/remote/working-tree
   state before touching anything.
2. Create or safely resume `feature/<JIRA-STORY-KEY>` from an up-to-date `main`.
3. Confirm the ticket belongs to the authorized Jira board/project before retrieving or
   analyzing it.
4. Walk the stages below, stopping for your explicit approval at each checkpoint.

To resume an in-progress ticket, give the same story key again — the orchestrator
re-checks current branch state, existing artifacts, and prior approvals before
continuing; it does not assume unattended progress happened while you were away.

## Approval checkpoints

Approval is required at: requirements, architecture, design review, implementation plan,
**each** implementation task, review remediation, acceptance of reviewed changes, and
publication. Silence, an agent handoff, an approval for a different scope, and
unattended/background execution never count as approval. Approving the PR document does
not by itself authorize commit/push/PR creation — one explicit reply must approve the
document **and** authorize all three operations together before any of them run.

## Branch lifecycle

- Base/return branch: `main`.
- Ticket branches: `feature/<JIRA-STORY-KEY>`, created from an up-to-date `main`.
- No ticket implementation, and no framework maintenance, happens directly on `main`.
- After a verified PR is created, the orchestrator safely returns to an up-to-date
  `main` (fast-forward only) without merging the PR or discarding any work. The next
  story always starts from fresh `main`, even if a prior PR is still open.
- Unrelated uncommitted work already in the tree is never auto-stashed, committed, or
  discarded — you'll be asked how to preserve it before ticket work proceeds.

## Repository layout

```text
README.md                        This file.
CHANGELOG.md                      Root changelog (Unreleased + released sections).
CLAUDE.md                         Claude Code entry point and activation notes.
.github/
  copilot-instructions.md         Shared workflow rules — the single source of truth.
  agents/*.agent.md               Nine bounded-responsibility agent definitions.
  instructions/*.instructions.md  Stage-specific rules (architecture, code, Jira board,
                                   requirements, testing).
  prompts/*.prompt.md             Eight stage-entry prompts (01-requirements through
                                   08-create-pr).
  skills/*/SKILL.md               Eight matching skills: purpose, inputs, workflow,
                                   validation checklist, outputs.
  hooks/README.md                 Documented manual/agent checks — NOT executable hooks
                                   unless separately verified and built for your runtime.
docs/                              Created only as real stages run and are approved:
  requirements.md, architecture.md, design-review.md, impl-plan.md,
  code-review-report.md, verification-report.md, pr-description.md
  archive/<JIRA-STORY-KEY>/        Historical artifacts, preserved only by agreement.
```

## Root changelog

`CHANGELOG.md` at the repository root is the single active change log, kept under an
`Unreleased` section until entries are tied to a verified PR/story reference. There is
no competing `docs/changelog.md` — do not create one.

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
| Jira board name | `EPAM-CAPSTONE-PJ-KK` |
| Jira board ID | `422507` |
| Jira project key | `EPMCDMETST` |
| Jira project name | `EPM-CDME-TEST` |
| Base/return branch | `main` |
| Ticket branch convention | `feature/<JIRA-STORY-KEY>` |

Any change to the authorized board/project must be explicitly approved before the
framework uses the replacement. See `.github/instructions/jira-board.instructions.md`.
