# Design Review — EPMCDMETST-81236

Independent review of approved `docs/architecture.md` against approved
`docs/requirements.md`, performed by `design-review-agent` (fresh instance, no
authorship bias from the architecture stage), with a second, targeted independent
re-check after remediation.

**Result**: No Critical findings. 5 Major findings were raised; all 5 are now
RESOLVED after two remediation rounds. 1 Minor finding and 1 Minor finding introduced
by remediation are RESOLVED. 4 Advisory findings are noted and accepted as-is
(non-blocking by design — see Validation checklist in
`.claude/skills/design-review/SKILL.md`, which requires explicit human disposition
only for Critical/Major findings).

## Major findings and disposition

### M1 — `in_stock` typed as plain `bool` couldn't be "cleared" (contradicts R5)
- Evidence: original architecture had `FilterCriteria.in_stock` as `bool`, with no
  "unset" state, while R5/AC5.1 requires clearing an individual filter.
- Impact: AC5.1 unimplementable for the availability filter as documented.
- Disposition: **Fix architecture.** `in_stock` retyped to `Optional[bool]`
  (`None` = no filter). Independently re-checked: **RESOLVED**.

### M2 — `category`/`brand` OR-within-type filtering (AC2.2) had no list-typed field
- Evidence: no field type was stated anywhere for `category`/`brand`, so the claimed
  OR-within-type behavior had no underlying representation.
- Impact: AC2.2 coverage was asserted, not evidenced.
- Disposition: **Fix architecture.** Both retyped to `Optional[list[str]]`.
  Independently re-checked: **RESOLVED**.

### M3 — AC6.1 ("meaningful message when no products match") had no real coverage, and requirements.md never scoped display/UI out
- Evidence: architecture only delivers `items=[]`/`total_count=0`; requirements.md's
  original "Out of scope" section didn't carve out message/UI rendering.
- Impact: AC6.1 as originally approved couldn't be demonstrated as satisfied by
  anything this story builds.
- Disposition: **Amend requirements.** Added an out-of-scope line excluding
  message/UI rendering for AC6.1 from this story; architecture's coverage-map row and
  Error flows section both point at the same boundary with matching language.
  Independently re-checked: **RESOLVED**.

### M4 — Case-insensitive search / stable sort tie-break were architecture-invented, labeled "Confirmed" without genuine sign-off
- Evidence: requirements.md never raised these as open questions; architecture.md
  labeled them "Confirmed assumptions" with no distinct confirmation record.
- Impact: acceptance tests could be built against behavior never actually validated
  against business intent.
- Disposition: **Confirm explicitly.** First remediation attempt renamed the section
  to "Confirmed decisions" but pointed only at the same bundled approval covering the
  whole M1-M5 revision — independent re-check found this **PARTIALLY RESOLVED**
  (the claim of reconfirmation wasn't evidenced beyond the document's own say-so).
  Second remediation added a decision-log entry scoped *only* to these two behaviors,
  quoting the actual question asked ("M4 ... — how should this be resolved?") and the
  human's selected answer ("Confirm explicitly now"), separate from the bundled
  revision approval. Status: **RESOLVED** (scoped decision-log entry now distinguishes
  this from blanket document approval).

### M5 — `min_price`/`max_price` typing made "reject non-numeric" (AC7.3) potentially unreachable
- Evidence: if these fields were already `float`-typed, non-numeric input could never
  reach the validator.
- Impact: AC7.3 coverage claim unverifiable, or effectively dead code.
- Disposition: **Fix architecture.** Fields retyped `Optional[str]` (raw, uncoerced);
  `validate_price_range` performs coercion/rejection before `apply_filters` ever runs.
  Independently re-checked: **RESOLVED**. A follow-on Minor gap (New-1, below) in how
  coerced values reach `apply_filters` was also closed.

## Minor findings and disposition

### N1 — No test targets named for R5/R6 despite being claimed "covered"
- Disposition: added explicit test targets for both (unfiltered-when-unset for R5;
  well-formed empty `SearchResult` for R6). Independently re-checked: **RESOLVED**.

### New-1 — (introduced by M5 remediation) Mechanism for `str`→`float` coercion reaching `apply_filters` was unstated
- Disposition: clarified that `validate_price_range` returns coerced
  `(Optional[float], Optional[float])`, passed to `apply_filters` as separate
  arguments — `apply_filters` never reads the raw `str` fields directly. **RESOLVED**.

## Advisory findings — noted, accepted as-is, no action taken

- A1 — Inconsistent explicitness about the backend/UI scope boundary across R3/R5/R9
  vs. R6. Noted; not blocking, no change made.
- A2 — Data-flow diagram doesn't visually condition filtering on validation success.
  Noted; not blocking, no change made.
- A3 — Component diagram omits function-based modules (`filtering.py`, `sorting.py`,
  `pagination.py`, `validation.py`). Noted; not blocking, no change made.
- A4 — Requirements' residual "subject to confirmation" caveat never explicitly
  closed. Noted; not blocking, no change made.

## Decision log

```text
Story: EPMCDMETST-81236
Stage/Task: Design review
Scope/Revision: Full findings and disposition above — M1 (fix architecture), M2 (fix
  architecture), M3 (amend requirements), M4 (confirm explicitly, scoped decision-log
  entry), M5 (fix architecture), N1 (fix architecture), New-1 (fix architecture), A1-A4
  (noted, accepted as-is, no action)
Decision: approved
Date: 2026-12-22
```
