package pos;

import java.nio.file.*;
import java.io.*;
import java.util.*;

/** Small versioned local snapshot. The previous file survives a failed save. */
final class StoreFile {
    private final Path path;
    StoreFile(Path path) { this.path = path.toAbsolutePath(); }

    List<Ticket> read() throws IOException {
        if (Files.notExists(path)) return List.of();
        try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(path)))) {
            if (!"POS1".equals(in.readUTF())) throw new IOException("Unknown ledger format.");
            int size = in.readInt();
            if (size < 0) throw new IOException("Invalid record count.");
            var all = new ArrayList<Ticket>();
            for (int i = 0; i < size; i++) {
                String id = in.readUTF(), original = in.readUTF();
                int cash = in.readInt(), count = in.readInt();
                var lines = new ArrayList<Line>();
                for (int j = 0; j < count; j++)
                    lines.add(new Line(in.readUTF(), in.readUTF(), in.readInt(), in.readInt()));
                all.add(new Ticket(id, original, lines, cash));
            }
            if (in.read() != -1) throw new IOException("Unexpected ledger data.");
            return all;
        }
    }

    void write(List<Ticket> history) throws IOException {
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "till-", ".tmp");
        try {
            try (var out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                out.writeUTF("POS1");
                out.writeInt(history.size());
                for (Ticket t : history) {
                    out.writeUTF(t.id());
                    out.writeUTF(t.original());
                    out.writeInt(t.cash());
                    out.writeInt(t.lines().size());
                    for (Line line : t.lines()) {
                        out.writeUTF(line.sku());
                        out.writeUTF(line.name());
                        out.writeInt(line.unitPrice());
                        out.writeInt(line.qty());
                    }
                }
            }
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
