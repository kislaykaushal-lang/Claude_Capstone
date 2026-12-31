# Product search, filtering, sorting, and pagination (EPMCDMETST-81236)

## Jira reference

- Story: EPMCDMETST-81236 — "ShopSmart E-Commerce Product Discovery" (board
  `EPAM-CAPSTONE-PJ-KK` / `422507`, project `EPMCDMETST`), under Epic
  EPMCDMETST-81235. Board membership verified before requirements work began.

## Summary

Adds a self-contained `product_search` Python package implementing keyword search,
multi-value category/brand filtering (OR within a filter type, AND across filter
types), price-range validation, boolean in-stock filtering, sorting by price/rating
(asc/desc, stable tie-break), pagination (default page size 20, validated), and a
`ProductSearchService` that orchestrates all of the above against a repository
interface. Since the repository had no existing product catalog, backend, or data
model, this story's approved scope also defines that clean domain model and a
`ProductRepository` Protocol, backed for now by a 26-item mock dataset
(`mock_data.py`) — swapping in a real data source later should not require interface
changes.

## Changes

- `product_search/models.py` — `Product`, `FilterCriteria`, `SortOption`,
  `PaginationParams`, `SearchResult` dataclasses (data contracts).
- `product_search/repository.py` — `ProductRepository` Protocol.
- `product_search/mock_data.py` — 26 hardcoded `Product` instances and
  `MockProductRepository`.
- `product_search/validation.py` — `validate_price_range` / `InvalidPriceRangeError`.
- `product_search/filtering.py` — `apply_filters` (AND-across/OR-within logic).
- `product_search/sorting.py` — `apply_sort` (price/rating, asc/desc, stable).
- `product_search/pagination.py` — `apply_pagination` / `InvalidPaginationError`
  (validates `page`/`page_size` ≥ 1).
- `product_search/service.py` — `ProductSearchService.search()` orchestration.
- `tests/test_validation.py`, `tests/test_filtering.py`, `tests/test_sorting.py`,
  `tests/test_pagination.py`, `tests/test_service.py` — 38 tests total.
- `requirements-dev.txt` — adds `pytest` (dev-only test runner).
- `docs/requirements.md`, `docs/architecture.md`, `docs/design-review.md`,
  `docs/impl-plan.md`, `docs/code-review-report.md`, `docs/verification-report.md` —
  full SDLC workflow artifacts for this story, each with recorded human-approval
  decision logs per `CLAUDE.md` §3.
- `.gitignore` — added to exclude `__pycache__/`, `*.pyc`, and `.pytest_cache/`
  (generated files produced by running the test suite locally; not part of the
  reviewed change and excluded from this commit).

## Validation results (exact, not rounded up)

- `python -m pytest -v` → **38 passed, 0 failed**, run independently twice during
  verification (full detail in `docs/verification-report.md`).
- All 21 acceptance criteria (R1–R9, `docs/requirements.md`) traced to specific
  passing tests: **21/21 Passed, 0 Failed, 0 Unrun, 0 Inconclusive, 0 Not
  implemented.**
- No lint/type-check/build tooling exists in this repository beyond pytest; none was
  introduced.

## Limitations (carried over from code review / verification, not hidden)

- `validate_price_range` accepts the strings `"inf"`/`"nan"` as numeric (Python
  `float()` semantics) rather than rejecting them as AC7.3 intends. Explicitly
  reviewed and **accepted as-is** (`docs/code-review-report.md`) as a known,
  low-likelihood edge case; not fixed in this story, and not currently pinned by a
  regression test either way.
- `apply_sort` has no runtime guard on `SortOption.field`/`direction` beyond the
  `Literal` type hint — an invalid value reaches `getattr`/comparison with a less
  clear error than `validate_price_range`'s explicit error. Explicitly reviewed and
  **accepted as-is**; only reachable by a caller bypassing the typed interface.
- This story is backend-only: there is no UI/API layer. AC3.1 ("live results") and
  AC6.1 ("meaningful empty-result message") are verified at the backend-signal level
  only (fresh, uncached computation; well-formed `items=[], total_count=0`) per
  `docs/requirements.md`'s explicit out-of-scope note — message wording and
  rendering belong to a future consuming layer.

## Reviewer checklist

- [ ] `docs/requirements.md` R1–R9/AC IDs match this PR's actual behavior.
- [ ] `docs/architecture.md` data contracts (`FilterCriteria`, `SortOption`,
      `PaginationParams`, `SearchResult`) match `product_search/models.py` exactly.
- [ ] `docs/design-review.md` and `docs/code-review-report.md` dispositions
      (fixed / accepted-as-is) are reflected correctly in the current code.
- [ ] `python -m pytest -v` reproduces `38 passed, 0 failed` locally.
- [ ] The two accepted-as-is limitations above are acceptable to merge without
      further mitigation.
- [ ] No product/business-specific data source decision is implied beyond the
      approved mock-dataset scope.

🤖 Generated with [Claude Code](https://claude.com/claude-code)
