import pytest

from product_search.validation import InvalidPriceRangeError, validate_price_range


def test_valid_range_returns_coerced_floats():
    assert validate_price_range("10", "50") == (10.0, 50.0)


def test_both_none_passes_through():
    assert validate_price_range(None, None) == (None, None)


def test_min_greater_than_max_raises():
    with pytest.raises(InvalidPriceRangeError):
        validate_price_range("50", "10")


def test_negative_min_raises():
    with pytest.raises(InvalidPriceRangeError):
        validate_price_range("-5", "10")


def test_negative_max_raises():
    with pytest.raises(InvalidPriceRangeError):
        validate_price_range("5", "-10")


def test_non_numeric_min_raises():
    with pytest.raises(InvalidPriceRangeError):
        validate_price_range("abc", "10")


def test_non_numeric_max_raises():
    with pytest.raises(InvalidPriceRangeError):
        validate_price_range("5", "abc")
