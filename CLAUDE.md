# CLAUDE.md

This repository's agentic SDLC workflow is defined in Copilot-format configuration under
`.github/` — **not** in this file. Claude Code does not automatically load Copilot's
`.agent.md`, `.prompt.md`, or `instructions` files, so this file exists to point Claude at
them explicitly and to state what is and isn't verified for native Claude Code
integration in this repository.

## Read this first

The shared rulebook is `.github/copilot-instructions.md`. Read it in full before doing
any work under this framework — it defines the approval model, the branch lifecycle, the
Jira authorization boundaries, and the publication procedure. Every stage prompt and
skill below is written to be consistent with it; if anything appears to conflict, the
rulebook wins and the conflict should be reported, not silently resolved.

## How to start or resume the workflow

Give Claude a story key and the same instruction shown in `README.md`:

```text
Coordinate the SDLC workflow for <JIRA-STORY-KEY>.
Create or resume the ticket branch before requirements work.
Wait for my approval at every checkpoint.
```

Claude should then, in order:
1. Read `.github/copilot-instructions.md`.
2. Follow the branch-first lifecycle (§6 of that file) before touching Jira or any
   ticket-specific file.
3. Confirm the ticket belongs to the authorized board/project (§8) before retrieving or
   analyzing it.
4. Work through the stage prompts in `.github/prompts/`, in order, each paired with its
   skill in `.github/skills/`, stopping for explicit approval at every checkpoint in
   §3 of the rulebook.

To resume a ticket already in progress, give the same story key again. Claude re-checks
current branch/working-tree state and existing `docs/*.md` artifacts before continuing —
it does not assume unattended progress happened, and an old approval for a different
scope does not carry forward.

## Native Claude Code subagents

Project-level subagents are supported by this install (`.claude/agents/*.md`, verified
against Claude Code 2.1.281 — plain `.md` files, `name`/`description` required front
matter, optional `tools`/`model`, auto-discovered with no registration step). This
repository includes a `.claude/agents/` set adapted from the responsibilities in
`.github/agents/*.agent.md`, using that verified format and tool-name vocabulary.

What is **not** verified, and should not be assumed:
- That Copilot's `read`/`search`/`edit`/`execute` tool *categories* map one-to-one onto
  Claude Code's concrete tool names — the `.claude/agents/` files were written with
  Claude Code's actual tool names, chosen to match each Copilot agent's intended access
  level, not a mechanical translation.
- That any executable hook integration exists. `.github/hooks/README.md` is documented
  guidance only; no Claude Code hooks have been built or tested as part of this
  framework. Treat every check listed there as something the orchestrator or a human
  performs manually, not something the runtime enforces automatically.
- That Claude has access to Jira or GitHub tooling in any given session — that depends on
  the MCP servers or CLI tools configured for your environment, which this framework
  does not install or assume. If a required tool is missing, the orchestrator should
  report that blocker rather than claim the step ran.

## Approval model recap

Claude must treat the rules in `.github/copilot-instructions.md` §3–§4 as binding:
silence, a handoff between agents, an approval for a different scope, and unattended
execution are never approval. Approving a PR document does not by itself authorize
commit/push/PR creation — one explicit reply must authorize all three together.
