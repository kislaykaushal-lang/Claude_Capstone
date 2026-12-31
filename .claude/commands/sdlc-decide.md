---
description: Record your own approval, rejection or change request for a stage or task in the audit log.
argument-hint: "approved|changes_requested|rejected [task id] <comment>"
disable-model-invocation: true
---

The user typed this command to record their decision: `$ARGUMENTS`

1. Run `python scripts/sdlc_state.py status` to get the stage awaiting a decision.
2. The first word is the decision. A second word like `T3` is a task id. The rest is the
   comment, quoted exactly. If the decision or comment is missing, ask; never fill it in.
3. State the stage, the file and the decision. Add the record to the stage document
   (`CLAUDE.md` §3) first, because editing it afterwards makes the approval stale.
   For a task, add it to `implementation-log.md` instead of the plan.
4. Run `MSYS_NO_PATHCONV=1 python scripts/sdlc_state.py decision --stage <stage> [--task <id>] --decision <decision> --by "<git user.name>" --comment "<comment>"`
5. If it is refused, report the reason. Do not work around it.
