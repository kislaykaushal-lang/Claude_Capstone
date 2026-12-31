# How this project works

## In one paragraph

This repository turns a requirements page in Confluence into reviewed, tested code through AI agents, with a person approving each step. Claude Code runs the agents. Every action is written to an audit log, and the current state is calculated from that log. The first work item is an Expense Reimbursement backend (Java, Spring Boot) in `backend/`.

## The flow

```mermaid
flowchart TD
  P[Confluence page] --> R[1. Requirements]
  R -->|you approve| A[2. Architecture]
  A -->|you approve| D[3. Design review]
  D -->|you approve| L[4. Implementation plan]
  L -->|you approve| I[5. Build one task]
  I --> T[Test and review]
  T -->|problems| I
  T -->|more tasks| I
  T -->|all tasks done, you accept| V[7. Verification]
  V -->|you approve| PR[8. Pull request]
```

| # | Stage | What comes out | Who does the work |
|---|---|---|---|
| 1 | Requirements | `requirements.md`: numbered, testable requirements | `requirements-agent` |
| 2 | Architecture | `architecture.md`: components, data, interfaces | `architecture-agent` |
| 3 | Design review | `design-review.md`: findings and what was decided | `design-review-agent` |
| 4 | Implementation plan | `impl-plan.md`: small tasks in dependency order | `implementation-agent` |
| 5 | Implementation | code and tests, one task at a time | `implementation-agent` |
| 6 | Code review | `code-review-report.md` | `code-review-agent` |
| 7 | Verification | `verification-report.md` | `verification-agent` |
| 8 | Pull request | a real, open GitHub PR | `pr-agent` |

The main Claude Code session coordinates: it checks the branch, fetches the page, hands work to agents, asks you questions and records your decisions.

## Commands

Type these in Claude Code. Each is a file in `.claude/commands/`.

| Command | What it does | Example |
|---|---|---|
| `/sdlc-start` | Start or resume from a Confluence page title | `/sdlc-start Expense Reimbursement ... (PRD)` |
| `/sdlc-status` | Show the stage, what is blocking and the next step | `/sdlc-status` |
| `/sdlc-decide` | Record your approval or change request (only you) | `/sdlc-decide approved looks good` |
| `/sdlc-loop` | Build, test, review and fix the named tasks (only you) | `/sdlc-loop T2 T3` |
| `/sdlc-errors` | Explain errors and what to do about them | `/sdlc-errors` |
| `/sdlc-resolve` | Say you fixed a blocking problem (only you) | `/sdlc-resolve 42 access granted` |
| `/sdlc-check` | Test the framework and check its documents agree | `/sdlc-check` |

The stage procedures behind them are skills in `.claude/skills/` (one per stage).

## Subagents

Each is a file in `.claude/agents/` and gets only the tools its job needs.

| Agent | Job | Can change files? |
|---|---|---|
| `sdlc-orchestrator` | Describes the coordinator role | Documents and records |
| `requirements-agent` | Turns the page into requirements | No |
| `architecture-agent` | Designs the solution | No |
| `design-review-agent` | Challenges the design | No |
| `review-agent` | General independent review | No |
| `implementation-agent` | Plans, then writes code and tests | **Yes, the only coder** |
| `test-agent` | Runs a task's tests, returns PASS or FAIL | No (runs commands) |
| `code-review-agent` | Reviews changed code | No |
| `security-review-agent` | Looks for security problems | No |
| `verification-agent` | Runs final checks and reports evidence | No (runs commands) |
| `pr-agent` | Commits, pushes, opens the PR | **Yes, the only publisher** |
| `error-triage-agent` | Explains errors in the audit log | No |
| `docs-consistency-agent` | Finds documents that contradict the rules | No |

## The task loop (`/sdlc-loop`)

For each task you name: implement, test, review, fix. Fixing repeats until tests pass and no Critical, Major or Minor finding remains, for at most three fix rounds. Then the next task starts.

It stops and asks you if the limit is reached, a fix would change the design or add a dependency, or there is a permission or repeating error. It never accepts the changes, commits or opens a PR.

## Rules that keep it honest

- **You approve every step.** Silence is not approval. An approval expires if the document it covered changes.
- **Gates.** A specialist agent is blocked if an earlier stage is not approved, and code cannot be written for an unapproved task.
- **Confluence is the source of requirements**, from one authorized space only.
- **No work on `main`.** Each work item has its own `feature/` branch.
- **Publishing needs one explicit yes** for the exact files, commit and PR.
- **No invented results.** Reports state real test output.

The full rules are in `CLAUDE.md`, which wins over every other file.

## Audit log and errors

```text
docs/work-items/<work-item>/
  requirements.md, architecture.md, design-review.md, impl-plan.md, implementation-log.md
  audit/
    audit-log.json   every event, the only source of truth
    state.json       current state, calculated from the log
    report.md        plain-language report: where things stand, problems, approvals, what happened
    details.md       every agent run and event
```

Hooks in `.claude/settings.json` record your messages, agent runs and failed tool calls automatically. `scripts/sdlc_state.py` is the only thing that changes state.

| Error type | Examples | What happens |
|---|---|---|
| Temporary | timeout, rate limit, service unavailable | retried up to 3 times, then you are asked |
| Permission | 401, 403, not logged in | not retried; you grant access, then `/sdlc-resolve` |
| Other | bad input, missing file | not retried; the cause is fixed first |

## What you need

Claude Code, Git, Python 3, the GitHub CLI (`gh`), access to the Confluence space, and for the backend JDK 21 and Maven.

## Explaining it in two minutes

1. "Requirements live in Confluence. We point the tool at a page."
2. "Specialist agents turn it into requirements, design, a plan and code, one stage at a time."
3. "A person approves each stage, and the tool blocks anyone skipping ahead."
4. "Code is tested and reviewed by separate agents, and fixed in a limited loop."
5. "Everything is logged, so we can show who approved what and what failed."

## Limits worth saying out loud

- The log cannot prove who typed an approval; compare it with the recorded messages.
- Secret removal from the log is pattern-based. Read the log before publishing it.
- The hooks work only where this repository's settings are loaded.
- This is a new framework; parts of it, including some commands, have had little real use.
