package pos;

import java.nio.file.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;

/** Exercise the real Swing actions on an isolated data file and save the rendered view. */
public final class Walkthrough {
    static void snapshot(PosView view, Path target, String name) throws Exception {
        view.doLayout();
        view.recent.doLayout();
        var frame = new BufferedImage(2000,1240,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = frame.createGraphics();
        g.scale(2,2);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        view.printAll(g);
        g.dispose();
        ImageIO.write(frame, "png", target.resolve(name+".png").toFile());
    }

    public static void main(String[] args) throws Exception {
        Path out=Files.createDirectories(Path.of(args.length==0 ? "build/screens" : args[0]));
        var reg = new Register(new Ledger(new StoreFile(
            Files.createTempDirectory("pos-view-").resolve("demo.bin")),Product.catalogue()));
        SwingUtilities.invokeAndWait(() -> {
            try {
                var v = new PosView(reg);
                v.setSize(v.getPreferredSize());
                v.controls.get("add101").doClick(0);
                v.controls.get("add101").doClick(0);
                v.controls.get("add102").doClick(0);
                v.cash.setText("10");
                v.controls.get("pay").doClick(0);
                if (!v.status.getText().contains("Short by CNY 3.00")) throw new AssertionError("Tender");
                snapshot(v,out,"short");
                v.cash.setText("20");
                v.controls.get("pay").doClick(0);
                if (v.shown.change()!=700 || !v.receipt.getText().equals("S0001")) throw new AssertionError("Change");
                snapshot(v,out,"sale");
                v.controls.get("return").doClick(0);
                v.controls.get("add101").doClick(0);
                snapshot(v,out,"preview");
                v.controls.get("refund").doClick(0);
                if (v.shown.total()!=350 || reg.ledger.stock("101")!=11) throw new AssertionError("Refund");
                snapshot(v,out,"refund");
                v.controls.get("return").doClick(0);
                v.controls.get("add101").doClick(0);
                v.controls.get("add101").doClick(0);
                if (!v.status.getText().contains("Only 1") || reg.basket().total()!=350)
                    throw new AssertionError("Excess not blocked");
                snapshot(v,out,"limit");
                v.controls.get("clear").doClick(0);
                v.receipt.setText("R0001");
                v.controls.get("open").doClick(0);
                if (!v.shown.id().equals("R0001") || reg.ledger.history().size()!=2)
                    throw new AssertionError("Reload receipt");
                System.out.println("Swing walkthrough passed. Five screen captures in " + out);
            } catch (Exception error) { throw new RuntimeException(error); }
        });
    }
}
