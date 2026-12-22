from dataclasses import dataclass
from typing import Literal, Optional


@dataclass
class Product:
    id: str
    name: str
    category: str
    brand: str
    price: float
    in_stock: bool
    rating: float


@dataclass
class FilterCriteria:
    search_term: Optional[str] = None
    category: Optional[list[str]] = None
    brand: Optional[list[str]] = None
    min_price: Optional[str] = None
    max_price: Optional[str] = None
    in_stock: Optional[bool] = None


@dataclass
class SortOption:
    field: Literal["price", "rating"]
    direction: Literal["asc", "desc"]


@dataclass
class PaginationParams:
    page: int = 1
    page_size: int = 20


@dataclass
class SearchResult:
    items: list[Product]
    total_count: int
    page: int
    page_size: int
    total_pages: int
