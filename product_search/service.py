from typing import Optional

from product_search.filtering import apply_filters
from product_search.models import FilterCriteria, PaginationParams, SearchResult, SortOption
from product_search.pagination import apply_pagination
from product_search.repository import ProductRepository
from product_search.sorting import apply_sort
from product_search.validation import validate_price_range


class ProductSearchService:
    def __init__(self, repository: ProductRepository):
        self._repository = repository

    def search(
        self,
        criteria: FilterCriteria,
        sort: Optional[SortOption],
        pagination: PaginationParams,
    ) -> SearchResult:
        coerced_min, coerced_max = validate_price_range(criteria.min_price, criteria.max_price)

        products = self._repository.get_all()
        filtered = apply_filters(products, criteria, coerced_min, coerced_max)
        sorted_products = apply_sort(filtered, sort)
        page_items, total_count, total_pages = apply_pagination(sorted_products, pagination)

        return SearchResult(
            items=page_items,
            total_count=total_count,
            page=pagination.page,
            page_size=pagination.page_size,
            total_pages=total_pages,
        )
