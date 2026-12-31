---
description: Health check of the SDLC framework itself - run its tests and look for documents that contradict CLAUDE.md. Use after changing agents, skills or scripts.
---

1. Run `python -m unittest discover -s tests` and report the exact result.
2. Delegate to `docs-consistency-agent`.
3. Report both. Do not edit anything without approval.
