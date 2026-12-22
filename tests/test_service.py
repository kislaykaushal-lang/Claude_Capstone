import pytest

from product_search.mock_data import MockProductRepository
from product_search.models import FilterCriteria, PaginationParams, Product, SortOption
from product_search.service import ProductSearchService
from product_search.validation import InvalidPriceRangeError


class _CountingRepository:
    def __init__(self, products):
        self._products = products
        self.call_count = 0

    def get_all(self):
        self.call_count += 1
        return list(self._products)


def test_combined_filter_sort_pagination_returns_exact_expected_page():
    repo = MockProductRepository()
    service = ProductSearchService(repo)

    criteria = FilterCriteria(category=["Electronics"], in_stock=True)
    sort = SortOption(field="price", direction="asc")
    pagination = PaginationParams(page=1, page_size=3)

    result = service.search(criteria, sort, pagination)

    all_products = repo.get_all()
    expected_matches = sorted(
        [p for p in all_products if p.category == "Electronics" and p.in_stock],
        key=lambda p: p.price,
    )
    expected_ids = [p.id for p in expected_matches[:3]]

    assert [p.id for p in result.items] == expected_ids
    assert result.total_count == len(expected_matches)
    assert result.page == 1
    assert result.page_size == 3


def test_invalid_price_range_raises_without_touching_repository():
    repo = _CountingRepository([])
    service = ProductSearchService(repo)

    criteria = FilterCriteria(min_price="50", max_price="10")

    with pytest.raises(InvalidPriceRangeError):
        service.search(criteria, None, PaginationParams())

    assert repo.call_count == 0


def test_zero_match_returns_well_formed_empty_search_result():
    repo = MockProductRepository()
    service = ProductSearchService(repo)

    criteria = FilterCriteria(category=["NonexistentCategory"])
    result = service.search(criteria, None, PaginationParams())

    assert result.items == []
    assert result.total_count == 0
    assert result.total_pages == 0
    assert result.page == 1
    assert result.page_size == 20


def test_search_fetches_fresh_on_every_call_no_caching():
    products = [
        Product(id="P1", name="Mouse", category="Electronics", brand="Acme", price=10.0, in_stock=True, rating=4.0),
        Product(id="P2", name="Keyboard", category="Electronics", brand="Acme", price=20.0, in_stock=True, rating=4.0),
    ]
    repo = _CountingRepository(products)
    service = ProductSearchService(repo)

    result1 = service.search(FilterCriteria(search_term="Mouse"), None, PaginationParams())
    result2 = service.search(FilterCriteria(search_term="Keyboard"), None, PaginationParams())

    assert repo.call_count == 2
    assert [p.id for p in result1.items] == ["P1"]
    assert [p.id for p in result2.items] == ["P2"]


def test_search_result_items_carry_full_product_fields():
    repo = MockProductRepository()
    service = ProductSearchService(repo)

    result = service.search(
        FilterCriteria(search_term="Wireless Mouse"), None, PaginationParams()
    )

    assert len(result.items) == 1
    item = result.items[0]
    assert item.id == "P001"
    assert item.name == "Wireless Mouse"
    assert item.category == "Electronics"
    assert item.brand == "Logitech"
    assert item.price == 25.99
    assert item.in_stock is True
    assert item.rating == 4.5
