import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** B4: measurements at the expanded scale (100 x 8,000 = 800,000 passes). */
public class DecisionBench {
    static class SPass implements Serializable {
        private static final long serialVersionUID = 1L;
        String id, regNo, name, stop, validity; int route; double amount;
        SPass(int k) { id = String.format("P%07d", k); regNo = String.valueOf(192000000 + k % 999999); name = "Student " + k; route = 1 + k % 20; stop = "Stop " + k % 50; validity = "2027-03-31"; amount = 18500; }
    }
    static long usedMb() { System.gc(); System.gc(); Runtime r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()) / (1024 * 1024); }

    public static void main(String[] args) throws Exception {
        final int N = 800_000, Q = 200;
        Random rnd = new Random(7);
        String[] ids = new String[Q];
        for (int i = 0; i < Q; i++) ids[i] = String.format("P%07d", rnd.nextInt(N));
        System.out.println("Scale: " + N + " passes (100 x 8,000), " + Q + " random look-ups");

        // 1. text file
        Path txt = Files.createTempFile("big", ".txt");
        try (BufferedWriter w = Files.newBufferedWriter(txt)) { for (int k = 0; k < N; k++) w.write(new Pass(String.format("P%07d", k), "192000000", "Student " + k, 1 + k % 20, "Stop " + k % 50, "2027-03-31", 18500).toLine() + "\n"); }
        long t0 = System.nanoTime(); int hit = 0;
        for (int i = 0; i < 10; i++) { try (BufferedReader r = Files.newBufferedReader(txt)) { String l; while ((l = r.readLine()) != null) if (l.startsWith(ids[i] + "|")) { hit++; break; } } }
        double scanOne = (System.nanoTime() - t0) / 1e6 / 10;
        System.out.printf("Text file   : %d MB; scan per search = %.1f ms (avg of 10); %d searches = %.1f s%n", Files.size(txt) / 1048576, scanOne, Q, scanOne * Q / 1000);

        // 2. serialization
        List<SPass> list = new ArrayList<>(); Map<String, SPass> map = new HashMap<>();
        long base = usedMb();
        for (int k = 0; k < N; k++) { SPass p = new SPass(k); map.put(p.id, p); }
        long heap = usedMb() - base;
        Path ser = Files.createTempFile("big", ".ser");
        t0 = System.nanoTime();
        try (ObjectOutputStream o = new ObjectOutputStream(new BufferedOutputStream(new FileOutputStream(ser.toFile())))) { o.writeObject(map); }
        double wms = (System.nanoTime() - t0) / 1e6;
        map = null; usedMb();
        t0 = System.nanoTime();
        Map<String, SPass> back;
        try (ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(new FileInputStream(ser.toFile())))) { back = (Map<String, SPass>) in.readObject(); }
        double rms = (System.nanoTime() - t0) / 1e6;
        t0 = System.nanoTime(); for (String id : ids) back.get(id); double lk = (System.nanoTime() - t0) / 1e6;
        System.out.printf("Serialized  : file %d MB, heap for HashMap ~ %d MB, write %.0f ms, read (whole file, every start-up) %.0f ms, %d look-ups %.2f ms%n", Files.size(ser) / 1048576, heap, wms, rms, Q, lk);
        back = null;

        // 3. database
        try (Connection c = Db.open()) {
            for (String s : Files.readString(Paths.get("sql/create_table.sql")).split(";")) if (!s.replaceAll("--.*", "").isBlank()) c.createStatement().execute(s);
            t0 = System.nanoTime();
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO bus_pass VALUES (?,?,?,?,?,?,?)")) {
                for (int k = 0; k < N; k++) {
                    ps.setString(1, String.format("P%07d", k)); ps.setString(2, "192000000"); ps.setString(3, "Student " + k); ps.setInt(4, 1 + k % 20);
                    ps.setString(5, "Stop " + k % 50); ps.setString(6, "2027-03-31"); ps.setDouble(7, 18500); ps.addBatch();
                    if ((k + 1) % 1000 == 0) ps.executeBatch();
                }
                ps.executeBatch(); c.commit();
            }
            double load = (System.nanoTime() - t0) / 1e6;
            t0 = System.nanoTime();
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM bus_pass WHERE pass_id=?")) { for (String id : ids) { ps.setString(1, id); try (ResultSet rs = ps.executeQuery()) { rs.next(); } } }
            double q = (System.nanoTime() - t0) / 1e6;
            long t1 = System.nanoTime();
            try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM bus_pass WHERE route_no=?")) { ps.setInt(1, 7); try (ResultSet rs = ps.executeQuery()) { rs.next(); } }
            double routeMs = (System.nanoTime() - t1) / 1e6;
            System.out.printf("Database    : batch load of %d rows %.1f s; %d PK look-ups %.1f ms total (%.2f ms each); list-by-route count (index) %.1f ms; app heap stays small%n", N, load / 1000, Q, q, q / Q, routeMs);
        }
        Files.delete(txt); Files.delete(ser);
    }
}
