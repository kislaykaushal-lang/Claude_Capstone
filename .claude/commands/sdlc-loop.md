---
description: Implement, test, review and fix the named plan tasks one after another with agents in the background.
argument-hint: "<task ids in order, e.g. T2 T3 T4>"
disable-model-invocation: true
---

The user typed this command for exactly these tasks: `$ARGUMENTS`. Per `CLAUDE.md` §3 it
approves implementing those tasks and fixing test failures and review findings inside
their scope. It approves nothing else. If no task id was given, ask and stop.

First, for each listed task, add the approval record to `implementation-log.md` and run
`MSYS_NO_PATHCONV=1 python scripts/sdlc_state.py decision --stage implementation --task <id> --decision approved --by "<git user.name>" --comment "/sdlc-loop $ARGUMENTS"`.

Then take the tasks in the order given. Skip none; if one's dependencies are not done, stop.

1. **Implement:** `dispatch --stage implementation --task <id>`, then run
   `implementation-agent` for that task only.
2. **Test:** run `test-agent`.
3. **Review:** run `code-review-agent` on the task's changes, and `security-review-agent`
   in parallel when the task touches authentication, authorization, uploads or payments.
4. **Fix:** on `FAIL` or any Critical, Major or Minor finding, dispatch the same task again
   and give `implementation-agent` the exact findings. Then repeat from step 2. The state
   tool allows the first implementation and three fix rounds.
5. **Next:** when tests pass and no Critical, Major or Minor finding remains, write the
   result in `implementation-log.md`, run
   `python scripts/sdlc_state.py task-done --task <id> --comment "<test and review result>"`
   and start the next task.

Run agents in the background and continue when each reports. Post one line per step.

Stop and ask the user when: the round limit is reached; a fix needs a change to
requirements, architecture, plan or a dependency outside the architecture; an error is a
permission error or keeps failing; or a finding needs a choice only they can make.

At the end, report each task's test counts, coverage, fixes made and open Advisory items.
Do not record acceptance of the changes, commit, push or open a PR.
