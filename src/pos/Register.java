package pos;

import java.io.IOException;

/** GRASP controller for one till, called serially on the Swing event thread. */
final class Register {
    final Ledger ledger;
    private Basket basket = new Basket();

    Register(Ledger ledger) { this.ledger = ledger; }
    Basket basket() { return basket; }
    void newSale() { basket = new Basket(); }

    void enterItem(String sku, int quantity) {
        basket.add(ledger.find(sku), quantity, ledger.stock(sku));
    }

    Ticket pay(String amount) throws IOException {
        var sale = new Ticket(ledger.nextId(true), "", basket.lines(), Money.parse(amount));
        ledger.post(sale);
        newSale();
        return sale;
    }
}
