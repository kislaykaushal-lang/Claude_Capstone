from typing import Protocol

from product_search.models import Product


class ProductRepository(Protocol):
    def get_all(self) -> list[Product]:
        ...
