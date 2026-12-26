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
        check("Unknown receipt", refused(() -> reg.startReturn("S0999")));
        reg.startReturn("s0001");
        check("Item absent from sale", refused(() -> reg.enterReturn("105",1)));
        var revised = new ArrayList<>(products);
        revised.set(0, new Product("101","Whole milk",425,12));
        var repriced = new Register(new Ledger(file,revised));
        repriced.startReturn("S0001");
        repriced.enterReturn("101",1);
        check("Sale price survives repricing", repriced.basket().total()==350);
        check("Sale and return modes separated", refused(() -> repriced.pay("20")) &&
              refused(() -> repriced.enterItem("102",1)));
        check("Empty refund", refused(reg::refund));
        reg.enterReturn("101",1);
        check("Repeated entry cannot exceed sale", refused(() -> reg.enterReturn("101",2)) &&
              reg.basket().total()==350);
        Ticket back = reg.refund();
        check("Partial refund and net cash", back.id().equals("R0001") && back.original().equals("S0001")
              && back.cash()==350 && sale.total()-back.cash()==950 && reg.ledger.stock("101")==11);
        check("Return ID cannot start a return", refused(() -> reg.startReturn("R0001")));
        reg.startReturn("S0001");
        check("Cumulative over-return refused", refused(() -> reg.enterReturn("101",2)) &&
              reg.ledger.history().size()==2 && reg.ledger.stock("101")==11);
        reg.enterReturn("101",1);
        reg.enterReturn("102",1);
        check("Multi-line remainder", reg.refund().total()==950 && reg.ledger.stock("101")==12 &&
              reg.ledger.stock("102")==8);
        reg.startReturn("S0001");
        check("Already fully refunded", refused(() -> reg.enterReturn("102",1)));
        check("Reload after refunds", new Ledger(file,products).remaining(sale,"101")==0);
        Path obstacle = tmp.resolve("blocked");
        Register blocked = new Register(new Ledger(new StoreFile(obstacle.resolve("x")),products));
        blocked.enterItem("101",1);
        Files.createFile(obstacle);
        boolean failed = false;
        try { blocked.pay("5"); } catch (java.io.IOException ex) { failed=true; }
        check("Failed write preserves basket and stock", failed && blocked.basket().total()==350 &&
              blocked.ledger.history().isEmpty() && blocked.ledger.stock("101")==12);
        reg.newSale();
        reg.enterItem("102",1);
        reg.newSale();
        check("Cancel unposted basket", reg.basket().lines().isEmpty() && reg.ledger.stock("102")==8);
        check("No second refund without receipt", refused(reg::refund));
        Files.delete(obstacle);
        Files.delete(tmp.resolve("till.bin"));
        Files.delete(tmp);
        System.out.println(count + " checks passed.");
    }
}
