package pos;

import java.io.IOException;
import java.util.*;

/** Source of truth for both stock and sale history. Single writer. */
final class Ledger {
    private final StoreFile file;
    private final List<Product> products;
    private List<Ticket> history;

    Ledger(StoreFile file, List<Product> products) throws IOException {
        this.file = file;
        this.products = List.copyOf(products);
        this.history = file.read();
    }

    List<Ticket> history() { return List.copyOf(history); }
    List<Product> products() { return products; }

    Product find(String sku) {
        return products.stream().filter(p -> p.sku().equals(sku)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown product code."));
    }

    int stock(String sku) {
        int units = find(sku).opening();
        for (Ticket t : history)
            for (Line line : t.lines())
                if (line.sku().equals(sku)) units += t.isSale() ? -line.qty() : line.qty();
        return units;
    }

    String nextId(boolean sale) {
        long number = history.stream().filter(t -> t.isSale() == sale).count() + 1;
        return (sale ? "S" : "R") + String.format(Locale.ROOT,"%04d",number);
    }

    void post(Ticket ticket) throws IOException {
        if (!ticket.id().equals(nextId(ticket.isSale())))
            throw new IllegalArgumentException("This receipt is out of sequence.");
        var next = new ArrayList<>(history);
        next.add(ticket);
        file.write(next);
        history = next;
    }
}
