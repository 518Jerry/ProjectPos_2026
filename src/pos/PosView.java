package pos;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.*;
import java.util.List;

/** Cashier view. Prices and quantities come from the domain objects. */
final class PosView extends JPanel {
    static final Color NAVY = new Color(0x142F42), GREEN = new Color(0x006A5B),
        PALE = new Color(0xE2F2ED), INK = new Color(0x1C3547), GREY = new Color(0x53697A),
        LIGHT = new Color(0xEDF2F5), WHITE = Color.WHITE, RED = new Color(0xAC3827);
    final Register register;
    final JTextField cash = new JTextField(), receipt = new JTextField();
    final Map<String,JButton> controls = new HashMap<>();
    final JComboBox<String> recent = new JComboBox<>();
    Ticket shown;
    JLabel status;

    PosView(Register register) {
        this.register = register;
        setPreferredSize(new Dimension(1000,620));
        setLayout(null);
        setBackground(LIGHT);
        initField(receipt); initField(cash);
        receipt.addActionListener(e -> controls.get("open").doClick());
        cash.addActionListener(e -> { if (controls.containsKey("pay")) controls.get("pay").doClick(); });
        recent.setFont(font(15, false));
        recent.addActionListener(e -> {
            if (recent.getSelectedIndex() > 0 && recent.getSelectedItem()!=null)
                receipt.setText((String) recent.getSelectedItem());
        });
        render();
    }

    static Font font(int size, boolean bold) {
        return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, size);
    }

    static void initField(JTextField field) {
        field.setFont(font(18,false));
        field.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(0x9EB2C0)),BorderFactory.createEmptyBorder(0,9,0,9)));
    }

    <T extends JComponent> T put(T c, int x, int y, int w, int h) {
        c.setBounds(x,y,w,h);
        add(c);
        return c;
    }

    JLabel label(String text, int x, int y, int w, int h, int size, Color color, boolean bold) {
        JLabel l = put(new JLabel(text),x,y,w,h);
        l.setFont(font(size,bold)); l.setForeground(color);
        return l;
    }

    void bg(Color color,int x,int y,int w,int h) {
        var p = put(new JPanel(),x,y,w,h);
        p.setBackground(color);
    }

    interface Command { void run() throws IOException; }

    void button(String id,String text,Color color,Color fg,int x,int y,int w,int h,Command command) {
        JButton b=put(new JButton(text),x,y,w,h);
        b.setBackground(color); b.setForeground(fg); b.setFont(font(15,true));
        b.setBorder(BorderFactory.createEmptyBorder(0,0,0,0));
        b.setFocusPainted(false); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addActionListener(e -> {
            try { command.run(); render(); }
            catch (IllegalArgumentException ex) { error(ex.getMessage()); }
            catch (IOException ex) { error("Save failed. Check the data folder and try again."); }
        });
        controls.put(id,b);
    }

    void error(String message) { status.setForeground(RED); status.setText(message); }

    void render() {
        removeAll(); controls.clear();
        Ledger db = register.ledger;
        Ticket sale = register.original();
        boolean returns = sale != null;
        label("Campus Market",26,9,270,44,25,WHITE,true);
        label("REGISTER   01",259,14,180,38,13,new Color(0xAEDBD2),true);
        long net = db.history().stream().mapToLong(t -> t.isSale()? t.total():-t.total()).sum();
        label("Net cash   CNY  " + java.math.BigDecimal.valueOf(net,2).toPlainString(),615,11,355,42,18,WHITE,true)
            .setHorizontalAlignment(SwingConstants.RIGHT);
        bg(NAVY,0,0,1000,64);

        button("clear",shown!=null || register.basket().lines().isEmpty() ? "New sale":"Cancel basket",
               NAVY,WHITE,26,80,145,40,() -> { register.newSale(); shown=null; cash.setText(""); });
        label("Receipt ID",201,80,90,40,15,GREY,true);
        put(receipt,292,80,129,40);
        recent.removeAllItems(); recent.addItem("History");
        var list = db.history();
        for (int i=list.size()-1;i>=0;i--) recent.addItem(list.get(i).id());
        put(recent,433,80,142,40);
        button("open","View receipt",WHITE,NAVY,590,80,168,40,() -> {
            requireClear();
            shown=db.history().stream().filter(t -> t.id().equalsIgnoreCase(receipt.getText().trim()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Receipt not found."));
            register.newSale();
        });
        button("return","Start return",GREEN,WHITE,772,80,202,40,() -> {
            requireClear(); register.startReturn(receipt.getText()); shown=null; cash.setText("");
        });

        label(returns ? "Items on " + sale.id() : "Product catalogue",44,151,335,38,21,INK,true);
        label(returns ? "Eligible" : "In stock",314,157,90,30,14,GREY,true);
        int row=0;
        for (Product p:db.products()) {
            if (returns && sale.lines().stream().noneMatch(l -> l.sku().equals(p.sku()))) continue;
            int y = 201 + row++ * 58;
            int price = returns ? sale.line(p.sku()).unitPrice() : p.price();
            int limit = returns ? db.remaining(sale,p.sku()) : db.stock(p.sku());
            label(p.sku(),44,y,45,44,14,GREY,false);
            label(p.name(),91,y,152,44,16,INK,true);
            label(Money.show(price),242,y,68,44,16,INK,false);
            label(String.valueOf(limit),331,y,44,44,16,INK,true);
            button("add"+p.sku(),"+ 1",PALE,GREEN,397,y+3,59,37,() -> {
                if (returns) register.enterReturn(p.sku(),1);
                else { register.enterItem(p.sku(),1); shown=null; }
            });
            bg(LIGHT,44,y+50,412,1);
        }
        bg(WHITE,26,139,450,420);

        String heading = shown==null ? (returns?"Return basket":"Current sale"):
            (shown.isSale() ? "Sale receipt  ":"Refund receipt  ")+shown.id();
        label(heading,515,151,355,38,21,INK,true);
        label("CNY",878,154,73,36,14,GREY,true).setHorizontalAlignment(SwingConstants.RIGHT);
        List<Line> lines=shown!=null ? shown.lines() : register.basket().lines();
        if (lines.isEmpty()) label(returns ? "Select the items to refund." : "Use + 1 to add a product.",
                                  516,215,405,40,17,GREY,false);
        row=0;
        for (Line line:lines) {
            int y=199+row++*35;
            label(line.name(),515,y,155,34,16,INK,false);
            label(line.qty()+"  x  "+Money.show(line.unitPrice()),680,y,110,34,16,GREY,false);
            label(Money.show(line.amount()),788,y,86,34,16,INK,true).setHorizontalAlignment(SwingConstants.RIGHT);
            if (shown==null) button("remove"+line.sku(),"Clear",LIGHT,GREY,889,y+3,62,28,
                () -> register.basket().remove(line.sku()));
        }
        bg(LIGHT,515,416,436,2);
        boolean refund = shown==null ? returns : !shown.isSale();
        int total = shown==null ? register.basket().total() : shown.total();
        label(refund?"Cash refund":"Sale total",515,425,204,48,21,INK,true);
        label(Money.show(total),736,425,215,48,29,GREEN,true).setHorizontalAlignment(SwingConstants.RIGHT);
        if (shown!=null) {
            String detail = shown.isSale() ? "Cash   "+Money.show(shown.cash())+"      Change   "+Money.show(shown.change())
                : "Original sale   "+shown.original()+"       Paid in cash";
            label(detail,515,487,436,47,18,GREEN,true);
        } else if (returns) {
            button("refund","Confirm cash refund",GREEN,WHITE,515,487,436,47,() -> {
                shown=register.refund(); receipt.setText(shown.original());
            });
        } else {
            label("Cash in",515,487,87,47,15,GREY,true);
            put(cash,597,487,141,47);
            button("pay","Take payment",GREEN,WHITE,752,487,199,47,() -> {
                shown=register.pay(cash.getText()); receipt.setText(shown.id()); cash.setText("");
            });
        }
        bg(WHITE,494,139,480,420);
        String message = shown!=null ? "Saved   /   "+shown.id()+"     Inventory and cash balance updated."
            : returns ? "Return   /   "+sale.id()+"     Original prices apply. Clear removes a whole line."
            : "Cash sale    /    Prices include tax. Clear removes a whole line.";
        status=label(message,28,568,945,38,16,shown==null?GREY:GREEN,true);
        revalidate(); repaint();
    }

    private void requireClear() {
        if (!register.basket().lines().isEmpty())
            throw new IllegalArgumentException("Finish or cancel the basket first.");
    }
}
