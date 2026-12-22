# Architecture — EPMCDMETST-81236

**Story**: EPMCDMETST-81236 — "ShopSmart E-Commerce Product Discovery"
**Based on**: approved `docs/requirements.md`
**Stack**: Python, pytest for tests. Package: `product_search/`.

This repository had no existing source code, language, or test-framework convention
prior to this story; Python/pytest was selected explicitly for this story (no
existing convention was overridden).

## Component responsibilities

| Component | File | Owns |
|---|---|---|
| `Product` | `models.py` | Domain entity: `id, name, category, brand, price, in_stock, rating` |
| `FilterCriteria`, `SortOption`, `PaginationParams`, `SearchResult` | `models.py` | Typed request/response contracts |
| `ProductRepository` (Protocol) | `repository.py` | Abstraction over the data source — `get_all() -> list[Product]` |
| `MockProductRepository` | `mock_data.py` | In-memory static dataset implementing `ProductRepository` |
| `validate_price_range` / `InvalidPriceRangeError` | `validation.py` | R7 — price range validation |
| `apply_filters` | `filtering.py` | R1–R3 — keyword search + category/brand/price/availability filtering with AND-across/OR-within logic |
| `apply_sort` | `sorting.py` | R4 — price/rating ascending/descending |
| `apply_pagination` | `pagination.py` | R8 — paging with default size 20, total/page metadata |
| `ProductSearchService` | `service.py` | Orchestrates: validate → fetch → filter → sort → paginate → `SearchResult` |

## Requirement coverage map

| Req | AC | Component |
|---|---|---|
| R1 | AC1.1 | `apply_filters` (search_term) |
| R2 | AC2.1–2.4 | `apply_filters`, `FilterCriteria.in_stock: Optional[bool]` |
| R3 | AC3.1 | `ProductSearchService.search` (always recomputed, no caching) |
| R4 | AC4.1–4.3 | `apply_sort` |
| R5 | AC5.1–5.2 | `FilterCriteria` contract — every field is `Optional`, so omitting/clearing a field means "no filter on that dimension" |
| R6 | AC6.1 | `SearchResult.items=[]`/`total_count=0` — message rendering is caller-side; see requirements.md's out-of-scope note |
| R7 | AC7.1–7.4 | `validate_price_range` / `InvalidPriceRangeError` |
| R8 | AC8.1–8.3 | `apply_pagination` |
| R9 | AC9.1–9.2 | `Product` model fields |

## Data contracts

Every `FilterCriteria` field is `Optional`, which is what makes R5's "clear an
individual filter" meaningful — clearing a field sets it back to `None`/absent,
removing that dimension's constraint entirely:

```python
class FilterCriteria:
    search_term: Optional[str] = None
    category: Optional[list[str]] = None   # OR within list; None/empty = no filter
    brand: Optional[list[str]] = None       # OR within list; None/empty = no filter
    min_price: Optional[str] = None         # raw input, NOT pre-coerced
    max_price: Optional[str] = None         # validate_price_range coerces to float or
                                             # raises InvalidPriceRangeError — this is what
                                             # makes AC7.3 (reject non-numeric) reachable
    in_stock: Optional[bool] = None         # None = no filter; True/False = filter

class SortOption:
    field: Literal["price", "rating"]
    direction: Literal["asc", "desc"]

class PaginationParams:
    page: int = 1
    page_size: int = 20

class SearchResult:
    items: list[Product]
    total_count: int
    page: int
    page_size: int
    total_pages: int
```

`ProductSearchService.search` calls `validate_price_range(criteria.min_price,
criteria.max_price)` first; it returns the coerced `(min_price: Optional[float],
max_price: Optional[float])` or raises `InvalidPriceRangeError`. `ProductSearchService`
passes those coerced values to `apply_filters` as separate arguments —
`apply_filters` never reads `criteria.min_price`/`criteria.max_price` (the raw,
`str`-typed fields) directly.

## Data flow

```mermaid
flowchart TD
    Caller -->|FilterCriteria, SortOption, PaginationParams| Service[ProductSearchService]
    Service -->|min_price, max_price| Validation[validate_price_range]
    Validation -->|raises InvalidPriceRangeError| Caller
    Service -->|get_all| Repo[(ProductRepository)]
    Repo -->|list of Product| Service
    Service --> Filtering[apply_filters]
    Filtering --> Sorting[apply_sort]
    Sorting --> Pagination[apply_pagination]
    Pagination -->|SearchResult| Caller
```

## Components

```mermaid
classDiagram
    class ProductSearchService {
      +search(criteria, sort, pagination) SearchResult
    }
    class ProductRepository {
      <<interface>>
      +get_all() list~Product~
    }
    class MockProductRepository
    class FilterCriteria
    class SortOption
    class PaginationParams
    class SearchResult
    class Product
    ProductSearchService --> ProductRepository
    ProductRepository <|.. MockProductRepository
    ProductSearchService ..> FilterCriteria
    ProductSearchService ..> SortOption
    ProductSearchService ..> PaginationParams
    ProductSearchService --> SearchResult
    MockProductRepository --> Product
    SearchResult --> Product
```

## Error flows

- `InvalidPriceRangeError` (min > max, negative, non-numeric) propagates uncaught to
  the caller with a clear message — never clamped (AC7.4). Non-numeric input is
  reachable because `min_price`/`max_price` arrive as raw strings, not pre-coerced
  floats (see Data contracts).
- Zero matches is a normal success result (`items=[]`, `total_count=0`), not an error.
  Per requirements.md's out-of-scope note, rendering the "no products match" message
  (AC6.1) is a caller/UI concern outside this story; the backend's full contribution is
  this empty-but-well-formed result.

## Configuration

- Default page size: 20 (`PaginationParams.page_size`), overridable per call (AC8.2).

## Security/privacy, reliability/observability

Explicitly not applicable: no auth, no PII, static mock dataset, no network/deployment
target in this story's scope.

## Testing approach

- Unit tests per module (`filtering`, `sorting`, `pagination`, `validation`), one test
  class per requirement group, directly exercising each AC.
- Explicit targets for R5/R6: a filtering test asserting `FilterCriteria` with all
  fields unset returns every product unfiltered (R5), and a filtering test asserting a
  criteria combination with zero matches returns a well-formed empty `SearchResult`
  (R6).
- One integration test on `ProductSearchService.search` combining filters + sort +
  pagination together (AC8.3).

## Alternatives considered

1. **Decomposed modules per concern** vs. one monolithic service method — chosen for
   independent per-requirement testability; monolithic rejected (would blur 9 distinct
   AC groups into one untestable function).
2. **Repository abstraction (`Protocol`) + mock implementation** vs. hardcoding the
   mock list in the service — chosen because the approved requirements' scope decision
   already mandates a data-source-agnostic interface; hardcoding rejected as it
   violates that.
3. **Raise `InvalidPriceRangeError`** vs. a `Result`/`Either` return type — chosen as
   idiomatic Python with no existing convention to override; Result-type rejected as
   unnecessary ceremony with no requirement needing composable error chains.
4. **In-memory Python list for mock data** vs. a JSON/CSV fixture file — chosen for
   zero I/O and no new dependency; file-based rejected as unneeded indirection for this
   scope.
5. **1-indexed pagination** vs. 0-indexed — chosen as the more natural caller-facing
   convention; 0-indexed rejected as less intuitive for the stated use case.

## Confirmed decisions

1. Keyword search (R1) is a **case-insensitive substring match** against product name.
2. Sort (R4) uses a **stable sort** that preserves original dataset order for equal
   price/rating values.

Both were raised as architecture-stage inferences in the initial draft, flagged by
independent design review (finding M4) as needing real sign-off rather than blanket
document approval. A follow-up independent re-check confirmed this specific gap was
not yet closed by the general revision approval alone, so a separately scoped
decision-log entry below records the actual question asked and answer given for these
two behaviors specifically.

## Decision log

```text
Story: EPMCDMETST-81236
Stage/Task: Architecture
Scope/Revision: Full architecture document above (components, data flow, coverage map,
  error flows, testing approach, alternatives, confirmed assumptions)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: Architecture — design-review remediation (M1, M2, M3, M4, M5)
Scope/Revision: Added explicit Data contracts section (FilterCriteria/SortOption/
  PaginationParams/SearchResult field types), updated coverage map rows R2/R5/R6,
  updated Error flows, added R5/R6 test targets, renamed "Confirmed assumptions" to
  "Confirmed decisions" with explicit reconfirmation of case-insensitive search (R1)
  and stable sort tie-breaking (R4)
Decision: approved
Date: 2026-12-22
```

```text
Story: EPMCDMETST-81236
Stage/Task: Architecture — design-review finding M4 resolution (scoped, not bundled)
Scope/Revision: Two specific behavioral confirmations, asked and answered separately
  from the general M1-M5 remediation approval: (1) R1 keyword search uses
  case-insensitive substring matching against product name; (2) R4 sort uses a stable
  sort preserving original dataset order for products with equal price/rating values.
  Asked via explicit question "M4 (case-insensitive search and stable sort
  tie-breaking were invented at architecture stage and labeled 'Confirmed' without
  being raised as requirements-stage open questions) — how should this be resolved?"
  with option "Confirm explicitly now": human selected that option, confirming both
  behaviors as the intended design rather than an architecture-invented guess.
Decision: approved
Date: 2026-12-22
```
