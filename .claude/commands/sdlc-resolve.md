---
description: Record that you fixed a failure or granted access, so the blocked work item can continue.
argument-hint: "<event number> <what you fixed or granted>"
disable-model-invocation: true
---

The user typed this command to clear a failure: `$ARGUMENTS`

The first word is the event number; the rest is the comment, quoted exactly. If either is
missing, run `python scripts/sdlc_state.py status`, show the open failures and ask. Then run
`python scripts/sdlc_state.py resolve --failure <number> --by "<git user.name>" --comment "<comment>"`
and report the new status. Do not retry anything unless asked.
