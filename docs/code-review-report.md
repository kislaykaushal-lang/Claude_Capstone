# Code Review Report — EPMCDMETST-81236

Independent review of the `product_search/` package and `tests/` by `code-review-agent`
(fresh instance, no authorship bias from implementation). Scope: all files created in
T1-T8 (the entire feature — nothing pre-existing was touched).

The agent could not execute tests itself (no shell access in that instance) and
flagged the "31 passed" claim in `docs/impl-plan.md` as needing real re-verification.
The orchestrator independently re-ran `python -m pytest -v` and confirmed **31
passed, 0 failed** at the time of review — current, not stale.

## Positive confirmations (no finding)

- No secrets/credentials anywhere in the reviewed files.
- `requirements-dev.txt` contains only `pytest` — no unapproved dependency.
- `InvalidPriceRangeError` propagation in `service.py` matches the architecture's
  error flow exactly (validation before repository fetch, error propagates
  uncaught).
- Filtering's AND-across/OR-within logic and all Data Contract field types match
  `docs/architecture.md` exactly.
- Stable-sort tie-breaking and case-insensitive keyword search match the explicitly
  confirmed architecture decisions and are directly tested.

## Findings and disposition

### Major — Pagination has no validation of `page`/`page_size`
- Evidence: `product_search/pagination.py` performed no bounds checking.
  `PaginationParams(page_size=0)` on a non-empty list raised an unhandled
  `ZeroDivisionError`. `PaginationParams(page=-1)` didn't error at all — Python's
  slice semantics silently returned the first 5 products as a plausible-looking but
  wrong page.
- Impact: violates AC8.3 ("pagination stays correct... with active filters and sort
  order") for invalid input; the negative-page case is a silent correctness bug, not
  a crash, so it's the more dangerous of the two.
- Disposition: **Fix it.** Added `InvalidPaginationError`; `apply_pagination` now
  raises it for `page < 1` or `page_size < 1`. 4 new tests added (T9). Full suite:
  38 passed.

### Minor — `"inf"`/`"nan"` strings pass price validation as "valid" numbers
- Evidence: `float("inf")`/`float("nan")` succeed in `validation.py`'s `_coerce`,
  bypassing the negative/min>max checks (NaN comparisons are always `False`); a
  resulting `min_price=inf` then silently excludes every real product in
  `filtering.py` rather than raising a validation error.
- Impact: contrary to AC7.3/AC7.4's intent, but requires a deliberately unusual
  input string to trigger; no normal UI/API caller would send `"inf"` by accident.
- Disposition: **Accept as-is.** Recorded as a known limitation for this story; not
  fixed.

### Minor — `apply_sort` has no runtime guard on `sort.field`/`sort.direction`
- Evidence: `SortOption.field`/`direction` are `Literal` type hints only, not
  runtime-enforced. An unexpected `field` value reaches `getattr(p, sort.field)`
  with no default, raising a bare `AttributeError` rather than a clear domain error;
  an invalid `direction` silently defaults to ascending with no error.
- Impact: inconsistent error-handling style versus `validate_price_range`, but only
  reachable via a caller bypassing the typed interface (e.g. constructing
  `SortOption` with an invalid literal despite the type hint).
- Disposition: **Accept as-is.** Recorded as a known limitation for this story; not
  fixed.

### Advisory — AC5.1 ("clear an individual filter") had no isolated test
- Disposition: **Fixed (test added).** `test_clearing_one_filter_leaves_other_active`
  added to `tests/test_filtering.py` (T10): sets category+brand, then clears brand
  only, asserting category still constrains while brand does not.

### Advisory — R3/AC3.1 ("no caching, always fresh") was not explicitly verified
- Disposition: **Fixed (test added).** `test_search_fetches_fresh_on_every_call_no_caching`
  added to `tests/test_service.py` (T10): two `.search()` calls with different
  criteria, asserting the repository is called fresh each time with results that
  reflect each call's own criteria.

### Advisory — `SearchResult` item field content never asserted end-to-end
- Disposition: **Fixed (test added).** `test_search_result_items_carry_full_product_fields`
  added to `tests/test_service.py` (T10): asserts every `Product` field (name, price,
  category, brand, in_stock, rating), not just `.id`, survives through the full
  pipeline.

## Decision log

```text
Story: EPMCDMETST-81236
Stage/Task: Code review — findings disposition
Scope/Revision: 1 Major (fix — T9), 2 Minor (accept as-is), 3 Advisory test gaps
  (fix — T10)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: Code review — acceptance of reviewed changes
Scope/Revision: product_search/ package (all files), tests/ (all files), as they
  stand after T9/T10 remediation; full suite 38 passed, 0 failed
Decision: approved — given separately from, and after, the findings-disposition
  approval above
Date: 2026-12-22
```
