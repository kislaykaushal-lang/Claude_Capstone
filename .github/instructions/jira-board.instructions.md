---
description: Jira authorization boundaries and board-membership verification rules. Applies to every agent that reads, analyzes, creates, or links a Jira ticket.
applyTo: "**"
---

# Jira Board Instructions

Full context: [`copilot-instructions.md`](../copilot-instructions.md) §1, §8.

## Authorized scope (this repository instance)

| Setting | Value |
|---|---|
| Board name | `EPAM-CAPSTONE-PJ-KK` |
| Board ID | `422507` |
| Project key | `EPMCDMETST` |
| Project name | `EPM-CDME-TEST` |

These are the only Jira board/project this workflow may touch. A ticket sharing the
project key is **not** sufficient evidence of board membership on its own — board
membership must be confirmed independently (board issue list, or JQL filtered by both
board and project).

## Before retrieving or analyzing any ticket

1. Confirm the supplied story key is on the authorized board, using the board's issue
   list or board-filtered JQL plus the authorized project key.
2. If board membership or access cannot be confirmed, stop and report why — do not
   proceed on a best guess.
3. Never inspect, recommend, link, or modify a ticket outside this board, even as a
   side reference ("this looks related to TICKET-123 on another board").

## Before creating a ticket

1. Show the board, project, issue type, and summary you intend to create, in the main
   conversation.
2. Wait for explicit human approval of exactly that content.
3. Create the ticket only in the authorized project.
4. After creation, verify the new issue actually appears on the authorized board. Stop
   and report a mismatch instead of assuming it will resolve itself.

## What never implies Jira edit authorization

Framework generation or maintenance, requirements analysis, running any stage of this
workflow, or creating a GitHub PR — none of these authorize creating or editing a Jira
ticket. Jira edits need their own explicit approval under the rules above, every time.

## Changing the authorized board/project

Requires explicit human approval before the replacement value is used anywhere in this
workflow (prompts, agents, skills, or any artifact). Do not swap it in quietly because a
ticket "seems to belong" somewhere else.
