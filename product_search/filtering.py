from typing import Optional

from product_search.models import FilterCriteria, Product


def apply_filters(
    products: list[Product],
    criteria: FilterCriteria,
    coerced_min: Optional[float],
    coerced_max: Optional[float],
) -> list[Product]:
    result = []
    for product in products:
        if criteria.search_term and criteria.search_term.lower() not in product.name.lower():
            continue
        if criteria.category and product.category not in criteria.category:
            continue
        if criteria.brand and product.brand not in criteria.brand:
            continue
        if coerced_min is not None and product.price < coerced_min:
            continue
        if coerced_max is not None and product.price > coerced_max:
            continue
        if criteria.in_stock is not None and product.in_stock != criteria.in_stock:
            continue
        result.append(product)
    return result
