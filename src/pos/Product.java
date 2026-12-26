package pos;

import java.util.List;

record Product(String sku, String name, int price, int opening) {
    static List<Product> catalogue() {
        return List.of(new Product("101", "Whole milk", 350, 12),
                       new Product("102", "Wheat bread", 600, 8),
                       new Product("103", "Green tea", 450, 16),
                       new Product("104", "Rice crackers", 780, 9),
                       new Product("105", "Orange juice", 850, 10),
                       new Product("106", "Dark chocolate", 1250, 5));
    }
}
