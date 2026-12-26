package pos;

import java.nio.file.*;
import java.nio.channels.FileChannel;
import javax.swing.*;

public final class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Path root = args.length > 0 && args[0].equals("--demo")
                    ? Files.createTempDirectory("campus-till-") : Path.of("data");
                Files.createDirectories(root);
                var channel = FileChannel.open(root.resolve("register.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                var lock = channel.tryLock();
                if (lock == null) throw new IllegalStateException("This register is open in another window.");
                Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                    try { lock.close(); channel.close(); } catch (Exception ignored) {}
                }));
                var db = new Ledger(new StoreFile(root.resolve("ledger.bin")), Product.catalogue());
                JFrame frame = new JFrame("Campus Market  /  POS" + (root.isAbsolute() ? "  /  Demo" : ""));
                frame.setContentPane(new PosView(new Register(db)));
                frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
                frame.pack(); frame.setResizable(false); frame.setLocationRelativeTo(null); frame.setVisible(true);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null,"Cannot open register. " + e,
                    "Campus Market",JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
