from product_search.filtering import apply_filters
from product_search.models import FilterCriteria, Product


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


def test_keyword_search_case_insensitive():
    products = [_product(id="P1", name="Wireless Mouse"), _product(id="P2", name="Keyboard")]
    criteria = FilterCriteria(search_term="MOUSE")
    result = apply_filters(products, criteria, None, None)
    assert [p.id for p in result] == ["P1"]


def test_category_or_within_type():
    products = [
        _product(id="P1", category="Electronics"),
        _product(id="P2", category="Accessories"),
        _product(id="P3", category="Home"),
    ]
    criteria = FilterCriteria(category=["Electronics", "Accessories"])
    result = apply_filters(products, criteria, None, None)
    assert {p.id for p in result} == {"P1", "P2"}


def test_brand_or_within_type():
    products = [
        _product(id="P1", brand="Nike"),
        _product(id="P2", brand="Adidas"),
        _product(id="P3", brand="Puma"),
    ]
    criteria = FilterCriteria(brand=["Nike", "Adidas"])
    result = apply_filters(products, criteria, None, None)
    assert {p.id for p in result} == {"P1", "P2"}


def test_and_across_filter_types():
    products = [
        _product(id="P1", category="Electronics", brand="Nike", price=20.0, in_stock=True),
        _product(id="P2", category="Electronics", brand="Adidas", price=20.0, in_stock=True),
        _product(id="P3", category="Home", brand="Nike", price=20.0, in_stock=True),
        _product(id="P4", category="Electronics", brand="Nike", price=20.0, in_stock=False),
    ]
    criteria = FilterCriteria(category=["Electronics"], brand=["Nike"], in_stock=True)
    result = apply_filters(products, criteria, 10.0, 30.0)
    assert [p.id for p in result] == ["P1"]


def test_price_range_inclusive_boundaries():
    products = [
        _product(id="P1", price=10.0),
        _product(id="P2", price=20.0),
        _product(id="P3", price=30.0),
        _product(id="P4", price=9.99),
        _product(id="P5", price=30.01),
    ]
    result = apply_filters(products, FilterCriteria(), 10.0, 30.0)
    assert {p.id for p in result} == {"P1", "P2", "P3"}


def test_availability_in_stock_true():
    products = [_product(id="P1", in_stock=True), _product(id="P2", in_stock=False)]
    result = apply_filters(products, FilterCriteria(in_stock=True), None, None)
    assert [p.id for p in result] == ["P1"]


def test_availability_in_stock_false():
    products = [_product(id="P1", in_stock=True), _product(id="P2", in_stock=False)]
    result = apply_filters(products, FilterCriteria(in_stock=False), None, None)
    assert [p.id for p in result] == ["P2"]


def test_all_fields_unset_returns_everything():
    products = [_product(id="P1"), _product(id="P2"), _product(id="P3")]
    result = apply_filters(products, FilterCriteria(), None, None)
    assert [p.id for p in result] == ["P1", "P2", "P3"]


def test_zero_match_combination_returns_empty_list():
    products = [_product(id="P1", category="Electronics"), _product(id="P2", category="Home")]
    result = apply_filters(products, FilterCriteria(category=["Books"]), None, None)
    assert result == []


def test_clearing_one_filter_leaves_other_active():
    products = [
        _product(id="P1", category="Electronics", brand="Nike"),
        _product(id="P2", category="Electronics", brand="Adidas"),
        _product(id="P3", category="Home", brand="Nike"),
    ]
    both_set = apply_filters(
        products, FilterCriteria(category=["Electronics"], brand=["Nike"]), None, None
    )
    assert [p.id for p in both_set] == ["P1"]

    brand_cleared = apply_filters(
        products, FilterCriteria(category=["Electronics"], brand=None), None, None
    )
    assert {p.id for p in brand_cleared} == {"P1", "P2"}
