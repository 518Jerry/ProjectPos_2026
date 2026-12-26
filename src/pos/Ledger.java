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

    Ticket sale(String id) {
        return history.stream().filter(t -> t.isSale() && t.id().equalsIgnoreCase(id.trim()))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("Sale receipt not found."));
    }

    int remaining(Ticket sale, String sku) {
        int left = sale.line(sku).qty();
        for (Ticket t : history)
            if (t.original().equals(sale.id()))
                for (Line line : t.lines())
                    if (line.sku().equals(sku)) left -= line.qty();
        return left;
    }

    String nextId(boolean sale) {
        long number = history.stream().filter(t -> t.isSale() == sale).count() + 1;
        return (sale ? "S" : "R") + String.format(Locale.ROOT,"%04d",number);
    }

    void post(Ticket ticket) throws IOException {
        if (!ticket.id().equals(nextId(ticket.isSale())))
            throw new IllegalArgumentException("This receipt is out of sequence.");
        Set<String> seen = new HashSet<>();
        for (Line line : ticket.lines()) {
            if (!seen.add(line.sku())) throw new IllegalArgumentException("Duplicate ticket line.");
            if (ticket.isSale()) {
                if (line.qty() > stock(line.sku()) || line.unitPrice() != find(line.sku()).price())
                    throw new IllegalArgumentException("Check stock or price.");
            } else {
                Ticket source = sale(ticket.original());
                if (!ticket.original().equals(source.id()) ||
                    line.unitPrice() != source.line(line.sku()).unitPrice() ||
                    line.qty() > remaining(source, line.sku()))
                    throw new IllegalArgumentException("Return exceeds the original sale.");
            }
        }
        var next = new ArrayList<>(history);
        next.add(ticket);
        file.write(next);
        history = next;
    }
}
