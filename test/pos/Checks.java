package pos;

import java.nio.file.*;
import java.util.*;

public final class Checks {
    private static int count;
    private static void check(String label, boolean ok) {
        if (!ok) throw new AssertionError(label);
        System.out.printf("T%02d PASS  %s%n", ++count, label);
    }

    interface Action { void run() throws Exception; }
    static boolean refused(Action f) throws Exception {
        try { f.run(); return false; } catch (IllegalArgumentException expected) { return true; }
    }

    public static void main(String[] args) throws Exception {
        var products = Product.catalogue();
        var milk = products.get(0);
        var basket = new Basket();
        basket.add(milk, 1, 12);
        basket.add(milk, 1, 12);
        basket.add(products.get(1), 1, 8);
        check("Repeated scan and running total", basket.lines().size()==2 && basket.total()==1300);
        check("Zero quantity", refused(() -> basket.add(milk,0,12)));
        check("Cumulative stock limit", refused(() -> basket.add(milk,11,12)) && basket.total()==1300);
        basket.remove("102");
        check("Remove a line", basket.total()==700);
        check("Precise cash parsing", Money.parse("3.50")==350 && Money.show(5).equals("0.05"));
        check("Malformed cash", refused(() -> Money.parse("2.005")) && refused(() -> Money.parse("-1")));
        check("Empty sale", refused(() -> new Ticket("S0001","",List.of(),2000)));
        check("Insufficient tender", refused(() -> new Ticket("S0001","",basket.lines(),600)));
        check("Exact tender", new Ticket("S0001","",basket.lines(),700).change()==0);
        Path tmp = Files.createTempDirectory("checkout-test-");
        var file = new StoreFile(tmp.resolve("till.bin"));
        var reg = new Register(new Ledger(file,products));
        check("Unknown SKU", refused(() -> reg.enterItem("404",1)));
        reg.enterItem("101",2);
        reg.enterItem("102",1);
        check("Retry after short tender", refused(() -> reg.pay("10")) &&
              reg.ledger.stock("101")==12 && reg.basket().total()==1300 && reg.ledger.history().isEmpty());
        Ticket sale = reg.pay("20");
        check("Receipt and change", sale.id().equals("S0001") && sale.total()==1300 && sale.change()==700);
        check("Stock after sale", reg.ledger.stock("101")==10 && reg.ledger.stock("102")==7);
        check("Double checkout blocked", refused(() -> reg.pay("20")) && reg.ledger.history().size()==1);
        check("Reload after sale", new Ledger(file,products).stock("101")==10);
        // NEXT
        System.out.println(count + " checks passed.");
    }
}
