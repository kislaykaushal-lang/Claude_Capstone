# Implementation Plan — EPMCDMETST-81236

Based on approved `docs/requirements.md`, `docs/architecture.md`, `docs/design-review.md`.

No repository tooling exists yet (no `pyproject.toml`, no test runner configured).
T1 establishes the minimal tooling needed; no task adds dependencies beyond pytest,
which the architecture itself already specifies as the test framework.

Layout:

```text
product_search/
  __init__.py
  models.py
  repository.py
  mock_data.py
  validation.py
  filtering.py
  sorting.py
  pagination.py
  service.py
tests/
  test_validation.py
  test_filtering.py
  test_sorting.py
  test_pagination.py
  test_service.py
requirements-dev.txt
```

All test commands use `python -m pytest ...`, which adds the current directory to
`sys.path`, so no package install step is required.

## Tasks

### T1 — Project scaffolding
- **Purpose**: create the package/test directory skeleton and declare pytest as the
  only dev dependency, so later tasks have somewhere to put code and a way to run
  tests.
- **Files**: `product_search/__init__.py` (empty), `tests/` (directory),
  `requirements-dev.txt` (single line: `pytest`).
- **Requirement coverage**: none directly — infrastructure precondition for all tasks
  below.
- **Dependencies**: none. Dependency-ready immediately.
- **Steps**: create the directories and empty `__init__.py`; write
  `requirements-dev.txt`.
- **Tests**: none (no logic yet).
- **Validation**: `pip install -r requirements-dev.txt && python -m pytest --collect-only`
  (expect 0 tests collected, exit code 0 — confirms pytest is installed and discovery
  works before any code exists).
- **Blockers/rollback**: none expected. If `pip install` fails (no network/no pip),
  stop and report the blocker — do not substitute a different test runner.
- **Status**: DONE. Actual result (2026-12-22): `pip install -r requirements-dev.txt`
  installed `pytest-9.2.0` successfully (pip also printed an unrelated dependency
  warning: pre-existing tool `alita-mcp 0.1.31` wants `pytest~=8.3.5`, noted but not
  addressed — out of this story's scope). `python -m pytest --collect-only` collected
  0 items and exited with code **5**, not 0 as this task originally predicted — 5 is
  pytest's own documented exit code for "no tests collected," which is the correct,
  expected signal here, not a failure. Task approved and executed per decision log.

### T2 — Domain model and contracts (`models.py`)
- **Purpose**: define `Product`, `FilterCriteria`, `SortOption`, `PaginationParams`,
  `SearchResult` exactly per architecture's "Data contracts" section.
- **Files**: `product_search/models.py`.
- **Requirement coverage**: R9 (AC9.1–9.2 — `Product` fields incl. rating); type
  foundation for R2/R4/R5/R7/R8 used by later tasks.
- **Dependencies**: T1. Dependency-ready once T1 is done.
- **Steps**: implement as `@dataclass` (or `NamedTuple`) types with the exact field
  names/types from `docs/architecture.md`'s Data contracts section — `in_stock:
  Optional[bool]`, `category`/`brand: Optional[list[str]]`, `min_price`/`max_price:
  Optional[str]`, `SortOption.field: Literal["price","rating"]`, 1-indexed
  `PaginationParams.page`, default `page_size=20`.
- **Tests**: none beyond construction — these are plain data containers; behavior is
  tested through the modules that consume them (T4–T8).
- **Validation**: `python -m pytest --collect-only` (still 0 tests; confirms no
  import errors in the new module).
- **Blockers/rollback**: none expected.
- **Status**: DONE. Actual result (2026-12-22): `python -m pytest --collect-only`
  collected 0 items, exit code 5 (expected — no test files reference the module yet,
  so this alone doesn't prove the module imports cleanly). Additionally ran
  `python -c "from product_search.models import Product, FilterCriteria, SortOption,
  PaginationParams, SearchResult"` directly, which printed "models import OK" with no
  errors — confirms the module is syntactically valid and importable.

### T3 — Repository abstraction and mock dataset (`repository.py`, `mock_data.py`)
- **Purpose**: define the `ProductRepository` interface and a `MockProductRepository`
  with a static dataset varied enough to exercise every filter/sort/pagination case.
- **Files**: `product_search/repository.py`, `product_search/mock_data.py`.
- **Requirement coverage**: none directly — enables realistic tests for T5–T8 (R1,
  R2, R4, R8 all need varied data to be meaningfully tested).
- **Dependencies**: T2 (needs `Product`). Dependency-ready once T2 is done.
- **Steps**: `ProductRepository` as a `typing.Protocol` with `get_all() ->
  list[Product]`. `MockProductRepository.get_all()` returns a fixed, hardcoded list of
  at least 25 `Product` instances (to exercise the default page size of 20 — i.e. at
  least two pages), spanning multiple categories, multiple brands, a price range wide
  enough to test boundary filtering, mixed `in_stock` True/False, and varied/tied
  ratings (to exercise stable-sort tie-breaking).
- **Tests**: `tests/test_mock_data.py` is not planned separately — correctness of the
  fixture is implicitly verified by T5–T8's tests using it; no independent assertions
  about the fixture's exact contents are needed.
- **Validation**: `python -m pytest --collect-only`.
- **Blockers/rollback**: none expected.
- **Status**: DONE. Actual result (2026-12-22): direct import/execution check —
  `MockProductRepository().get_all()` returned 26 `Product` instances (exceeds the
  planned minimum of 25), spanning 5 categories (`Accessories`, `Books`, `Clothing`,
  `Electronics`, `Home`), multiple brands, price range $9.99–$999.99, 5 of 26 with
  `in_stock=False`, and several tied ratings (e.g. two at 4.5, three at 4.0, two at
  4.4) for later tie-break tests. No import errors.

### T4 — Price range validation (`validation.py`)
- **Purpose**: implement `validate_price_range` and `InvalidPriceRangeError`.
- **Files**: `product_search/validation.py`.
- **Requirement coverage**: R7 (AC7.1–7.4).
- **Dependencies**: T1 only (no dependency on T2/T3 — pure function over raw
  strings). Dependency-ready once T1 is done; can run in parallel with T2/T3.
- **Steps**: `validate_price_range(min_price: Optional[str], max_price: Optional[str])
  -> tuple[Optional[float], Optional[float]]`. Attempt numeric coercion of any
  non-`None` value; raise `InvalidPriceRangeError` with a clear message for
  non-numeric input (AC7.3), negative values (AC7.2), or coerced min > max (AC7.1).
  Never mutate/clamp the inputs on failure (AC7.4) — raise before returning anything.
- **Tests**: `tests/test_validation.py` — one case per AC: valid range passes and
  returns coerced floats; min > max raises; negative min raises; negative max raises;
  non-numeric min raises; non-numeric max raises; both bounds `None` passes through as
  `(None, None)`.
- **Validation**: `python -m pytest tests/test_validation.py -v`.
- **Blockers/rollback**: none expected.
- **Status**: DONE. Actual result (2026-12-22): `python -m pytest
  tests/test_validation.py -v` — 7 passed, 0 failed, in 0.04s. All 7 ACs (valid
  range, both-None pass-through, min>max, negative min, negative max, non-numeric
  min, non-numeric max) covered and passing.

### T5 — Filtering (`filtering.py`)
- **Purpose**: implement `apply_filters`.
- **Files**: `product_search/filtering.py`.
- **Requirement coverage**: R1 (AC1.1), R2 (AC2.1–2.4), R3 (AC3.1 — satisfied by the
  function always recomputing from current inputs, no caching), R5 (AC5.1–5.2).
- **Dependencies**: T2, T3 (needs `Product`/`FilterCriteria` and the mock dataset for
  tests). Dependency-ready once both are done.
- **Steps**: `apply_filters(products: list[Product], criteria: FilterCriteria,
  coerced_min: Optional[float], coerced_max: Optional[float]) -> list[Product]`.
  Keyword search: case-insensitive substring match on `product.name` when
  `criteria.search_term` is set. Category/brand: OR within each list when set (match
  if `product.category in criteria.category`), AND across different filter types.
  Price: inclusive range check using `coerced_min`/`coerced_max` when not `None`.
  Availability: exact match when `criteria.in_stock` is not `None`. Any unset
  (`None`) field applies no constraint on that dimension (R5).
- **Tests**: `tests/test_filtering.py` — one test per AC: keyword match (case
  variation); category OR; brand OR; AND across category+brand+price+availability
  combined; price range inclusive boundaries; availability True/False; all fields
  unset returns every product unfiltered (R5/AC5.1); a criteria combination with zero
  matches returns an empty list (supports R6 at the service level in T8).
- **Validation**: `python -m pytest tests/test_filtering.py -v`.
- **Blockers/rollback**: none expected.
- **Status**: DONE. Actual result (2026-12-22): `python -m pytest
  tests/test_filtering.py -v` — 9 passed, 0 failed, in 0.05s. Covers keyword
  case-insensitivity, category/brand OR-within, AND-across-types, inclusive price
  boundaries, both availability states, all-unset (R5), and zero-match (R6 support).

### T6 — Sorting (`sorting.py`)
- **Purpose**: implement `apply_sort`.
- **Files**: `product_search/sorting.py`.
- **Requirement coverage**: R4 (AC4.1–4.3).
- **Dependencies**: T2, T3. Dependency-ready once both are done.
- **Steps**: `apply_sort(products: list[Product], sort: Optional[SortOption]) ->
  list[Product]`. If `sort is None`, return `products` unchanged (stable, original
  order). Otherwise sort by `sort.field` ("price" or "rating") with
  `reverse=(sort.direction == "desc")`, using Python's stable `sorted()` so ties
  preserve original dataset order.
- **Tests**: `tests/test_sorting.py` — price ascending; price descending; rating
  ascending; rating descending; tie-breaking preserves original order (construct two
  products with equal price, assert their relative order is unchanged after sorting).
- **Validation**: `python -m pytest tests/test_sorting.py -v`.
- **Blockers/rollback**: none expected.
- **Status**: DONE. Actual result (2026-12-22): `python -m pytest
  tests/test_sorting.py -v` — 7 passed, 0 failed, in 0.05s. Covers price asc/desc,
  rating asc/desc, tie-break preservation in both directions, and no-sort-option
  passthrough.

### T7 — Pagination (`pagination.py`)
- **Purpose**: implement `apply_pagination`.
- **Files**: `product_search/pagination.py`.
- **Requirement coverage**: R8 (AC8.1–8.3).
- **Dependencies**: T2, T3. Dependency-ready once both are done.
- **Steps**: `apply_pagination(products: list[Product], pagination: PaginationParams)
  -> tuple[list[Product], int, int]` returning `(page_items, total_count,
  total_pages)`. 1-indexed `page`; default `page_size=20`; `total_pages =
  ceil(total_count / page_size)` (0 when `total_count == 0`).
- **Tests**: `tests/test_pagination.py` — first page of a >20-item list returns
  exactly 20 items; last (partial) page returns the remainder; `page_size` override
  works; empty input list returns `([], 0, 0)`; out-of-range page returns an empty
  page without error.
- **Validation**: `python -m pytest tests/test_pagination.py -v`.
- **Blockers/rollback**: none expected.
- **Status**: DONE. Actual result (2026-12-22): `python -m pytest
  tests/test_pagination.py -v` — 5 passed, 0 failed, in 0.05s. Covers full first
  page (20 items), partial last page, page_size override, empty input, and
  out-of-range page.

### T8 — Orchestration service (`service.py`)
- **Purpose**: implement `ProductSearchService.search`, wiring validation → repository
  fetch → filter → sort → paginate into one call.
- **Files**: `product_search/service.py`.
- **Requirement coverage**: R3 (AC3.1), R6 (AC6.1 — empty result contract), R7 (full
  integration — validation runs first and its error propagates uncaught), R8/AC8.3
  (pagination correctness combined with active filters and sort).
- **Dependencies**: T3, T4, T5, T6, T7 (needs every component). Dependency-ready once
  all four are done.
- **Steps**: `ProductSearchService(repository: ProductRepository)` with
  `.search(criteria: FilterCriteria, sort: Optional[SortOption], pagination:
  PaginationParams) -> SearchResult`. Call `validate_price_range` first (let
  `InvalidPriceRangeError` propagate uncaught); fetch `repository.get_all()`; run
  `apply_filters` with the coerced price bounds; run `apply_sort`; run
  `apply_pagination`; assemble and return `SearchResult`.
- **Tests**: `tests/test_service.py` — integration test combining a non-trivial
  filter + sort + pagination together and asserting the exact expected page of
  results (AC8.3); a test that an invalid price range raises `InvalidPriceRangeError`
  without touching the repository; a test that a filter combination matching nothing
  returns a well-formed `SearchResult(items=[], total_count=0, ...)` (AC6.1 at the
  contract level).
- **Validation**: `python -m pytest tests/test_service.py -v`, then the full suite
  `python -m pytest -v` to confirm no regressions across T4–T8.
- **Blockers/rollback**: if integration test reveals a contract mismatch between
  modules (e.g., coerced-value plumbing), fix within the already-approved interfaces
  from `docs/architecture.md` — do not redesign without routing back through
  `architecture-design`.
- **Status**: DONE. Actual result (2026-12-22): `python -m pytest
  tests/test_service.py -v` — 3 passed, 0 failed, in 0.06s (combined
  filter+sort+pagination exact-page assertion, invalid-range-never-touches-repository,
  zero-match well-formed empty result). Full suite `python -m pytest -v` — **31
  passed, 0 failed, in 0.06s** across all of T4–T8's tests combined, confirming no
  regressions. All 8 tasks (T1-T8) are now complete.

### T9 — Pagination validation (code-review remediation, Major finding)
- **Purpose**: fix the Major code-review finding — `apply_pagination` had no guard on
  `page`/`page_size`, causing an unhandled `ZeroDivisionError` for `page_size=0` and a
  silently wrong (but not erroring) page for negative `page` values.
- **Files**: `product_search/pagination.py`, `tests/test_pagination.py`.
- **Requirement coverage**: R8/AC8.3 (pagination must stay correct).
- **Dependencies**: T7 (already done).
- **Steps**: added `InvalidPaginationError`; `apply_pagination` now raises it when
  `page < 1` or `page_size < 1`, before any arithmetic.
- **Tests**: added `test_zero_page_raises`, `test_negative_page_raises`,
  `test_zero_page_size_raises`, `test_negative_page_size_raises`.
- **Validation**: `python -m pytest tests/test_pagination.py -v`.
- **Status**: DONE. Actual result (2026-12-22): 9/9 passed in `test_pagination.py`
  (5 original + 4 new).

### T10 — Advisory test-gap remediation (code-review, no production code change)
- **Purpose**: close 3 Advisory test gaps from code review: AC5.1 (clear an
  individual filter, isolated from "clear all"), R3/AC3.1 (no caching — fresh fetch
  per call), AC9.1/9.2 (full `SearchResult` item field content, not just `.id`).
- **Files**: `tests/test_filtering.py`, `tests/test_service.py`.
- **Dependencies**: T5, T8 (already done).
- **Steps**: added `test_clearing_one_filter_leaves_other_active` (filtering);
  `test_search_fetches_fresh_on_every_call_no_caching`,
  `test_search_result_items_carry_full_product_fields` (service).
- **Validation**: `python -m pytest -v` (full suite).
- **Status**: DONE. Actual result (2026-12-22): full suite — **38 passed, 0 failed,
  in 0.12s**.

## Dependency graph

```text
T1 → T2 → T3 ─┬─→ T5 ─┐
      │        ├─→ T6 ─┼─→ T8
      │        └─→ T7 ─┘
      └─────────────────→ T4 ─────────────────→ T8
```

T1 is the only task with no dependencies. T2 depends on T1. T3 depends on T2. T4
depends only on T1 and can proceed in parallel with T2/T3. T5, T6, T7 each depend on
T2 and T3. T8 depends on T4, T5, T6, and T7 together.

## Decision log

```text
Story: EPMCDMETST-81236
Stage/Task: Implementation plan
Scope/Revision: Full plan above (T1-T8, dependency graph, per-task tests/validation)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T1 — Project scaffolding
Scope/Revision: product_search/__init__.py (empty), tests/ directory,
  requirements-dev.txt (pytest)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T2 — Domain model and contracts
Scope/Revision: product_search/models.py (Product, FilterCriteria, SortOption,
  PaginationParams, SearchResult)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T3 — Repository abstraction and mock dataset
Scope/Revision: product_search/repository.py (ProductRepository Protocol),
  product_search/mock_data.py (MockProductRepository, 26 products)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T4 — Price range validation
Scope/Revision: product_search/validation.py (validate_price_range,
  InvalidPriceRangeError), tests/test_validation.py (7 tests)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T5 — Filtering
Scope/Revision: product_search/filtering.py (apply_filters),
  tests/test_filtering.py (9 tests)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T6 — Sorting
Scope/Revision: product_search/sorting.py (apply_sort), tests/test_sorting.py
  (7 tests)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T7 — Pagination
Scope/Revision: product_search/pagination.py (apply_pagination),
  tests/test_pagination.py (5 tests)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T8 — Orchestration service
Scope/Revision: product_search/service.py (ProductSearchService),
  tests/test_service.py (3 tests); full suite re-run (31 passed)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T9 — Pagination validation (code-review remediation)
Scope/Revision: product_search/pagination.py (InvalidPaginationError, page/page_size
  guards), tests/test_pagination.py (4 new tests). Approved via code-review findings
  disposition: "Fix it" selected for the Major pagination finding.
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: T10 — Advisory test-gap remediation (code-review)
Scope/Revision: tests/test_filtering.py (1 new test), tests/test_service.py (2 new
  tests). Approved via code-review findings disposition: "Add the 3 tests" selected
  for the 3 Advisory test-gap findings. Full suite re-run: 38 passed.
Decision: approved
Date: 2026-12-22
```
