package pos;

import java.util.List;

/** original is empty for a sale and holds the sale ID for a return. */
record Ticket(String id, String original, List<Line> lines, int cash) {
    Ticket {
        lines = List.copyOf(lines);
        if (lines.isEmpty()) throw new IllegalArgumentException("Add an item first.");
        int due = lines.stream().mapToInt(Line::amount).reduce(0, Math::addExact);
        if (original.isEmpty() && cash < due)
            throw new IllegalArgumentException("Short by CNY " + Money.show(due - cash) + ". Check the cash received.");
        if (!original.isEmpty() && cash != due)
            throw new IllegalArgumentException("The refund must match the return total.");
    }

    boolean isSale() { return original.isEmpty(); }
    int total() { return lines.stream().mapToInt(Line::amount).reduce(0, Math::addExact); }
    int change() { return cash - total(); }

    Line line(String sku) {
        return lines.stream().filter(l -> l.sku().equals(sku)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Item missing from the original receipt."));
    }
}
