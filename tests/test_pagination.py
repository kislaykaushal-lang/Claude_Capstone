import pytest

from product_search.models import PaginationParams, Product
from product_search.pagination import InvalidPaginationError, apply_pagination


def _products(n):
    return [
        Product(
            id=f"P{i}",
            name=f"Product {i}",
            category="Electronics",
            brand="Acme",
            price=float(i),
            in_stock=True,
            rating=4.0,
        )
        for i in range(1, n + 1)
    ]


def test_first_page_of_more_than_twenty_items():
    products = _products(25)
    page_items, total_count, total_pages = apply_pagination(products, PaginationParams())
    assert len(page_items) == 20
    assert [p.id for p in page_items] == [f"P{i}" for i in range(1, 21)]
    assert total_count == 25
    assert total_pages == 2


def test_partial_last_page():
    products = _products(25)
    page_items, total_count, total_pages = apply_pagination(products, PaginationParams(page=2))
    assert len(page_items) == 5
    assert [p.id for p in page_items] == [f"P{i}" for i in range(21, 26)]
    assert total_count == 25
    assert total_pages == 2


def test_page_size_override():
    products = _products(10)
    page_items, total_count, total_pages = apply_pagination(
        products, PaginationParams(page=1, page_size=4)
    )
    assert [p.id for p in page_items] == ["P1", "P2", "P3", "P4"]
    assert total_pages == 3


def test_empty_input_returns_empty_page():
    page_items, total_count, total_pages = apply_pagination([], PaginationParams())
    assert page_items == []
    assert total_count == 0
    assert total_pages == 0


def test_out_of_range_page_returns_empty_without_error():
    products = _products(5)
    page_items, total_count, total_pages = apply_pagination(products, PaginationParams(page=10))
    assert page_items == []
    assert total_count == 5
    assert total_pages == 1


def test_zero_page_raises():
    with pytest.raises(InvalidPaginationError):
        apply_pagination(_products(5), PaginationParams(page=0))


def test_negative_page_raises():
    with pytest.raises(InvalidPaginationError):
        apply_pagination(_products(5), PaginationParams(page=-1))


def test_zero_page_size_raises():
    with pytest.raises(InvalidPaginationError):
        apply_pagination(_products(5), PaginationParams(page=1, page_size=0))


def test_negative_page_size_raises():
    with pytest.raises(InvalidPaginationError):
        apply_pagination(_products(5), PaginationParams(page=1, page_size=-5))
