import math

from product_search.models import PaginationParams, Product


class InvalidPaginationError(ValueError):
    pass


def apply_pagination(
    products: list[Product], pagination: PaginationParams
) -> tuple[list[Product], int, int]:
    if pagination.page < 1:
        raise InvalidPaginationError("Page must be 1 or greater.")
    if pagination.page_size < 1:
        raise InvalidPaginationError("Page size must be 1 or greater.")

    total_count = len(products)
    page_size = pagination.page_size
    total_pages = math.ceil(total_count / page_size) if total_count else 0

    start = (pagination.page - 1) * page_size
    end = start + page_size
    page_items = products[start:end]

    return page_items, total_count, total_pages
