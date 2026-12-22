from product_search.models import Product

_PRODUCTS: list[Product] = [
    Product(id="P001", name="Wireless Mouse", category="Electronics", brand="Logitech", price=25.99, in_stock=True, rating=4.5),
    Product(id="P002", name="Mechanical Keyboard", category="Electronics", brand="Logitech", price=89.99, in_stock=True, rating=4.7),
    Product(id="P003", name="USB-C Hub", category="Accessories", brand="Generic", price=19.99, in_stock=False, rating=3.8),
    Product(id="P004", name="Bluetooth Headphones", category="Electronics", brand="Sony", price=149.99, in_stock=True, rating=4.5),
    Product(id="P005", name="Phone Case", category="Accessories", brand="Apple", price=29.99, in_stock=True, rating=4.0),
    Product(id="P006", name="Screen Protector", category="Accessories", brand="Generic", price=9.99, in_stock=True, rating=4.0),
    Product(id="P007", name="Smartphone", category="Electronics", brand="Apple", price=999.99, in_stock=True, rating=4.8),
    Product(id="P008", name="Smartphone", category="Electronics", brand="Samsung", price=899.99, in_stock=True, rating=4.6),
    Product(id="P009", name="Laptop Stand", category="Accessories", brand="Generic", price=39.99, in_stock=False, rating=3.9),
    Product(id="P010", name="Desk Lamp", category="Home", brand="IKEA", price=24.99, in_stock=True, rating=4.2),
    Product(id="P011", name="Office Chair", category="Home", brand="IKEA", price=199.99, in_stock=True, rating=4.1),
    Product(id="P012", name="Coffee Mug", category="Home", brand="Generic", price=12.99, in_stock=True, rating=4.3),
    Product(id="P013", name="Running Shoes", category="Clothing", brand="Nike", price=79.99, in_stock=True, rating=4.4),
    Product(id="P014", name="Running Shoes", category="Clothing", brand="Adidas", price=74.99, in_stock=False, rating=4.4),
    Product(id="P015", name="T-Shirt", category="Clothing", brand="Nike", price=19.99, in_stock=True, rating=4.0),
    Product(id="P016", name="Hoodie", category="Clothing", brand="Adidas", price=49.99, in_stock=True, rating=4.2),
    Product(id="P017", name="Novel: The Great Journey", category="Books", brand="Penguin", price=14.99, in_stock=True, rating=4.6),
    Product(id="P018", name="Cookbook", category="Books", brand="Penguin", price=22.99, in_stock=True, rating=4.3),
    Product(id="P019", name="Laptop", category="Electronics", brand="HP", price=649.99, in_stock=True, rating=4.3),
    Product(id="P020", name="Monitor", category="Electronics", brand="Samsung", price=229.99, in_stock=False, rating=4.5),
    Product(id="P021", name="Webcam", category="Electronics", brand="Logitech", price=59.99, in_stock=True, rating=4.1),
    Product(id="P022", name="Backpack", category="Accessories", brand="Nike", price=44.99, in_stock=True, rating=4.0),
    Product(id="P023", name="Water Bottle", category="Home", brand="Generic", price=9.99, in_stock=True, rating=3.7),
    Product(id="P024", name="Yoga Mat", category="Home", brand="Adidas", price=29.99, in_stock=True, rating=4.2),
    Product(id="P025", name="Wireless Charger", category="Electronics", brand="Apple", price=34.99, in_stock=False, rating=3.9),
    Product(id="P026", name="Desk Organizer", category="Home", brand="Generic", price=15.99, in_stock=True, rating=4.0),
]


class MockProductRepository:
    def get_all(self) -> list[Product]:
        return list(_PRODUCTS)
