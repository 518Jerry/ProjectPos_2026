package pos;

/** Immutable unit price snapshot in fen. */
record Line(String sku, String name, int unitPrice, int qty) {
    Line {
        if (qty < 1 || unitPrice < 0) throw new IllegalArgumentException("Check quantity and price.");
    }

    int amount() { return Math.multiplyExact(qty, unitPrice); }
}
