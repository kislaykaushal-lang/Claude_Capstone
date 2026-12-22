from product_search.models import Product, SortOption
from product_search.sorting import apply_sort


def _product(**overrides):
    defaults = dict(
        id="P1",
        name="Widget",
        category="Electronics",
        brand="Acme",
        price=10.0,
        in_stock=True,
        rating=4.0,
    )
    defaults.update(overrides)
    return Product(**defaults)


def test_sort_price_ascending():
    products = [_product(id="P1", price=30.0), _product(id="P2", price=10.0), _product(id="P3", price=20.0)]
    result = apply_sort(products, SortOption(field="price", direction="asc"))
    assert [p.id for p in result] == ["P2", "P3", "P1"]


def test_sort_price_descending():
    products = [_product(id="P1", price=30.0), _product(id="P2", price=10.0), _product(id="P3", price=20.0)]
    result = apply_sort(products, SortOption(field="price", direction="desc"))
    assert [p.id for p in result] == ["P1", "P3", "P2"]


def test_sort_rating_ascending():
    products = [_product(id="P1", rating=4.8), _product(id="P2", rating=3.5), _product(id="P3", rating=4.2)]
    result = apply_sort(products, SortOption(field="rating", direction="asc"))
    assert [p.id for p in result] == ["P2", "P3", "P1"]


def test_sort_rating_descending():
    products = [_product(id="P1", rating=4.8), _product(id="P2", rating=3.5), _product(id="P3", rating=4.2)]
    result = apply_sort(products, SortOption(field="rating", direction="desc"))
    assert [p.id for p in result] == ["P1", "P3", "P2"]


def test_tie_break_preserves_original_order_ascending():
    products = [_product(id="P1", price=10.0), _product(id="P2", price=10.0), _product(id="P3", price=5.0)]
    result = apply_sort(products, SortOption(field="price", direction="asc"))
    assert [p.id for p in result] == ["P3", "P1", "P2"]


def test_tie_break_preserves_original_order_descending():
    products = [_product(id="P1", price=10.0), _product(id="P2", price=10.0), _product(id="P3", price=20.0)]
    result = apply_sort(products, SortOption(field="price", direction="desc"))
    assert [p.id for p in result] == ["P3", "P1", "P2"]


def test_no_sort_option_returns_unchanged():
    products = [_product(id="P1"), _product(id="P2")]
    result = apply_sort(products, None)
    assert result == products
