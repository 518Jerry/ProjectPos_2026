package pos;

import java.io.IOException;

/** GRASP controller for one till, called serially on the Swing event thread. */
final class Register {
    final Ledger ledger;
    private Basket basket = new Basket();

    Register(Ledger ledger) { this.ledger = ledger; }
    Basket basket() { return basket; }
    private Ticket original;

    void newSale() { basket = new Basket(); original = null; }
    Ticket original() { return original; }

    void startReturn(String id) {
        Ticket source = ledger.sale(id);
        basket = new Basket();
        original = source;
    }

    void enterReturn(String sku, int quantity) {
        if (original == null) throw new IllegalArgumentException("Select a sale first.");
        Line paid = original.line(sku);
        int limit = ledger.remaining(original, sku);
        basket.add(new Product(sku, paid.name(), paid.unitPrice(), paid.qty()), quantity, limit);
    }

    void enterItem(String sku, int quantity) {
        if (original != null) throw new IllegalArgumentException("Finish the return first.");
        basket.add(ledger.find(sku), quantity, ledger.stock(sku));
    }

    Ticket refund() throws IOException {
        if (original == null) throw new IllegalArgumentException("Select a sale first.");
        var result = new Ticket(ledger.nextId(false), original.id(), basket.lines(), basket.total());
        ledger.post(result);
        newSale();
        return result;
    }

    Ticket pay(String amount) throws IOException {
        if (original != null) throw new IllegalArgumentException("A return needs a refund.");
        var sale = new Ticket(ledger.nextId(true), "", basket.lines(), Money.parse(amount));
        ledger.post(sale);
        newSale();
        return sale;
    }
}
