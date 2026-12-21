---
description: Rules for extracting and documenting requirements from a Jira story. Applies when producing or updating docs/requirements.md.
applyTo: "docs/requirements.md"
---

# Requirements Instructions

Full context: [`copilot-instructions.md`](../copilot-instructions.md) §2–§3.

## Source discipline

- Only board-verified Jira content (the ticket, linked tickets on the authorized board,
  and explicit human clarifications given in chat) counts as a requirements source.
- Preserve the Jira ticket's own identifiers (key, summary wording) and quote or closely
  paraphrase acceptance-criteria wording rather than rewording it beyond recognition.
- Label every statement in the document as one of: **source fact**, **interpretation**,
  **assumption**, or **question**. Assumptions are not requirements — they go in the
  open-questions list, not the requirements list.

## Structure of `docs/requirements.md`

1. **Ticket reference** — key, summary, link, last-synced timestamp.
2. **Numbered requirements** — stable IDs (`R1`, `R2`, …), each with the exact Jira
   wording it derives from.
3. **Numbered acceptance criteria** — stable IDs (`AC1.1`, `AC1.2`, …), mapped to the
   requirement they belong to.
4. **Preconditions / dependencies** — anything the ticket or a linked ticket states must
   already be true or already exist.
5. **Out of scope** — anything explicitly excluded by the ticket or by human
   clarification, stated as such (not inferred from silence).
6. **Scenario mapping** — each acceptance criterion mapped to at least one observable
   scenario (what a human or a test could check to confirm it).
7. **Open questions** — anything ambiguous or unstated, each with enough context that a
   human can answer it without re-reading the ticket.
8. **Decision log** — using the format in `copilot-instructions.md` §3, appended to as
   clarifications and approval happen.

## Approval

Do not mark requirements "approved" until the human has explicitly signed off on this
exact document revision in the main conversation, after open questions are resolved (or
explicitly deferred by the human). Architecture work does not start on an unapproved or
partially-open requirements document.
