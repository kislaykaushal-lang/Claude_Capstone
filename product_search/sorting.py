from typing import Optional

from product_search.models import Product, SortOption


def apply_sort(products: list[Product], sort: Optional[SortOption]) -> list[Product]:
    if sort is None:
        return products
    reverse = sort.direction == "desc"
    return sorted(products, key=lambda p: getattr(p, sort.field), reverse=reverse)
