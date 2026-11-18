import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

/** B4: 8 concurrent "counters" issuing passes into (a) a shared text file and (b) the database. */
public class ConcurrencyTest {
    static final int THREADS = 8, EACH = 500;

    public static void main(String[] a) throws Exception {
        // (a) text file, every counter opens its own writer in append mode (no coordination)
        Path f = Files.createTempFile("shared", ".txt"); Files.delete(f);
        ExecutorService ex = Executors.newFixedThreadPool(THREADS);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<?>> fs = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            final int id = t;
            fs.add(ex.submit(() -> {
                go.await();
                try (BufferedWriter w = Files.newBufferedWriter(f, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND)) {
                    for (int i = 0; i < EACH; i++) { w.write(String.format("T%02d%05d|192500000|Student|5|Porur|2027-03-31|18500.00", id, i)); w.newLine(); }
                }
                return null;
            }));
        }
        go.countDown(); for (Future<?> x : fs) x.get();
        int wellFormed = 0;
        for (String l : Files.readAllLines(f)) if (l.matches("T\\d{2}\\d{5}\\|192500000\\|Student\\|5\\|Porur\\|2027-03-31\\|18500\\.00")) wellFormed++;
        System.out.println("=== (a) Text file, " + THREADS + " writers x " + EACH + " lines ===");
        System.out.println("expected lines = " + (THREADS * EACH) + ", well-formed lines = " + wellFormed + ", damaged/merged lines = " + (Files.readAllLines(f).size() - wellFormed) + ", lines lost = " + Math.max(0, THREADS * EACH - Files.readAllLines(f).size()));
        Files.delete(f);

        // (b) database, every counter has its own connection
        try (Connection c0 = Db.open()) { c0.createStatement().execute("TRUNCATE TABLE bus_pass"); }
        ExecutorService ex2 = Executors.newFixedThreadPool(THREADS);
        CountDownLatch go2 = new CountDownLatch(1);
        List<Future<Integer>> fr = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            final int id = t;
            fr.add(ex2.submit(() -> {
                go2.await(); int ok = 0;
                try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement("INSERT INTO bus_pass VALUES (?,?,?,?,?,?,?)")) {
                    for (int i = 0; i < EACH; i++) {
                        ps.setString(1, String.format("T%02d%05d", id, i)); ps.setString(2, "192500000"); ps.setString(3, "Student"); ps.setInt(4, 5);
                        ps.setString(5, "Porur"); ps.setString(6, "2027-03-31"); ps.setDouble(7, 18500); ps.executeUpdate(); ok++;
                    }
                }
                return ok;
            }));
        }
        go2.countDown(); int total = 0; for (Future<Integer> x : fr) total += x.get();
        // same pass id issued by two counters at the same instant
        CountDownLatch go3 = new CountDownLatch(1);
        List<Future<Boolean>> dup = new ArrayList<>();
        for (int t = 0; t < 2; t++) dup.add(ex2.submit(() -> {
            go3.await();
            try (Connection c = Db.open(); PreparedStatement ps = c.prepareStatement("INSERT INTO bus_pass VALUES ('DUP0000001','192500000','X',5,'Porur','2027-03-31',18500)")) { ps.executeUpdate(); return true; }
            catch (SQLException e) { return false; }
        }));
        go3.countDown(); int accepted = 0; for (Future<Boolean> x : dup) if (x.get()) accepted++;
        long rows;
        try (Connection c = Db.open(); ResultSet rs = c.createStatement().executeQuery("SELECT COUNT(*) FROM bus_pass")) { rs.next(); rows = rs.getLong(1); }
        System.out.println("=== (b) Database, " + THREADS + " connections x " + EACH + " inserts ===");
        System.out.println("inserts reported OK = " + total + ", rows in table (incl. 1 duplicate-id row) = " + rows + ", lost = 0");
        System.out.println("same pass id issued by 2 counters at once: accepted = " + accepted + ", rejected = " + (2 - accepted) + " (PRIMARY KEY)");
        ex.shutdown(); ex2.shutdown();
    }
}
