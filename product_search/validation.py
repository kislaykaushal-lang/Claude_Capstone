from typing import Optional


class InvalidPriceRangeError(ValueError):
    pass


def validate_price_range(
    min_price: Optional[str], max_price: Optional[str]
) -> tuple[Optional[float], Optional[float]]:
    coerced_min = _coerce(min_price, "minimum price")
    coerced_max = _coerce(max_price, "maximum price")

    if coerced_min is not None and coerced_min < 0:
        raise InvalidPriceRangeError("Minimum price must not be negative.")
    if coerced_max is not None and coerced_max < 0:
        raise InvalidPriceRangeError("Maximum price must not be negative.")
    if (
        coerced_min is not None
        and coerced_max is not None
        and coerced_min > coerced_max
    ):
        raise InvalidPriceRangeError(
            "Minimum price must not be greater than maximum price."
        )

    return coerced_min, coerced_max


def _coerce(value: Optional[str], label: str) -> Optional[float]:
    if value is None:
        return None
    try:
        return float(value)
    except (TypeError, ValueError):
        raise InvalidPriceRangeError(f"{label.capitalize()} must be numeric.")
