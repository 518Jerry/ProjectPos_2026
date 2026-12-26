package pos;

import java.util.*;

final class Basket {
    private final Map<String, Line> lines = new LinkedHashMap<>();

    void add(Product item, int quantity, int limit) {
        if (quantity < 1) throw new IllegalArgumentException("Enter a positive quantity.");
        Line old = lines.get(item.sku());
        int previous = old == null ? 0 : old.qty();
        if (quantity > limit - previous)
            throw new IllegalArgumentException("Only " + limit + " available for " + item.name() + " in total.");
        lines.put(item.sku(), new Line(item.sku(), item.name(), item.price(), previous + quantity));
    }

    void remove(String sku) { lines.remove(sku); }
    List<Line> lines() { return List.copyOf(lines.values()); }
    int total() { return lines.values().stream().mapToInt(Line::amount).reduce(0, Math::addExact); }
}
