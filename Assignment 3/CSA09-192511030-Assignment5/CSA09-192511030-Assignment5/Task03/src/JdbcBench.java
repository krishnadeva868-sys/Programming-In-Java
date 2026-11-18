import java.nio.file.*;
import java.sql.*;
import java.util.*;

/** B3 driver: 10-record test, metadata check, timing table, transaction failure test. */
public class JdbcBench {
    static void run(Connection c, String sql) throws Exception { try (Statement s = c.createStatement()) { s.execute(sql); } }
    static long count(Connection c) throws SQLException { try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM bus_pass")) { r.next(); return r.getLong(1); } }
    static void recreate(Connection c) throws Exception {
        for (String s : Files.readString(Paths.get("sql/create_table.sql")).split(";"))
            if (!s.replaceAll("--.*", "").isBlank()) run(c, s);
    }

    public static void main(String[] a) throws Exception {
        try (Connection c = Db.open()) {
            recreate(c);
            System.out.println("=== 1. Insert 10 records with each approach ===");
            PassLoader.withStatement(c, Pass.generate(10, 1));
            PassLoader.withPrepared(c, Pass.generate(10, 11));
            PassLoader.withBatch(c, Pass.generate(10, 21), 1000);
            System.out.println("rows in table = " + count(c) + " (expected 30)");
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT * FROM bus_pass ORDER BY pass_id LIMIT 10")) {
                ResultSetMetaData md = rs.getMetaData();
                StringBuilder h = new StringBuilder();
                for (int i = 1; i <= md.getColumnCount(); i++) h.append(String.format("%-11s", md.getColumnName(i)));
                System.out.println(h);
                while (rs.next()) { StringBuilder b = new StringBuilder(); for (int i = 1; i <= md.getColumnCount(); i++) b.append(String.format("%-11s", rs.getString(i))); System.out.println(b); }
                System.out.println("--- ResultSetMetaData ---");
                for (int i = 1; i <= md.getColumnCount(); i++)
                    System.out.printf("col %d  %-11s %-10s size=%-3d nullable=%s%n", i, md.getColumnName(i), md.getColumnTypeName(i), md.getPrecision(i), md.isNullable(i) == 0 ? "NO" : "YES");
            }

            System.out.println("\n=== 2. Insertion time (ms) ===");
            recreate(c);
            PassLoader.withBatch(c, Pass.generate(1000, 5_000_000), 1000); run(c, "TRUNCATE TABLE bus_pass");   // warm-up
            int[] sizes = {1000, 10000, 100000};
            String[] names = {"Statement (auto-commit)", "PreparedStatement (auto-commit)", "PreparedStatement, 1 transaction", "PreparedStatement batch 1000 + tx"};
            System.out.printf("%-36s %10s %10s %10s%n", "Approach", "1,000", "10,000", "100,000");
            double[][] t = new double[4][3];
            for (int m = 0; m < 4; m++) {
                for (int s = 0; s < 3; s++) {
                    List<Pass> data = Pass.generate(sizes[s], 1);
                    run(c, "TRUNCATE TABLE bus_pass");
                    long t0 = System.nanoTime();
                    switch (m) { case 0 -> PassLoader.withStatement(c, data); case 1 -> PassLoader.withPrepared(c, data);
                                 case 2 -> PassLoader.withPreparedTx(c, data); default -> PassLoader.withBatch(c, data, PassLoader.BATCH_SIZE); }
                    t[m][s] = (System.nanoTime() - t0) / 1e6;
                    if (count(c) != sizes[s]) System.out.println("!! row count mismatch");
                }
                System.out.printf("%-36s %10.0f %10.0f %10.0f%n", names[m], t[m][0], t[m][1], t[m][2]);
            }
            System.out.printf("Speed-up of batch over Statement at 100,000 rows: %.1fx; over PreparedStatement: %.1fx%n", t[0][2] / t[3][2], t[1][2] / t[3][2]);

            System.out.println("\n=== 3. Forced failure halfway (row 500 of 1000 has amount 99999999, out of range for DECIMAL(8,2)) ===");
            List<Pass> bad = new ArrayList<>(Pass.generate(1000, 1));
            Pass b = bad.get(500); bad.set(500, new Pass(b.id(), b.regNo(), b.name(), b.route(), b.stop(), b.validity(), 99999999));
            run(c, "TRUNCATE TABLE bus_pass");
            try { PassLoader.withPrepared(c, bad); } catch (SQLException e) { System.out.println("auto-commit run failed: " + e.getMessage().split("\n")[0]); }
            System.out.println("auto-commit  -> rows left in table = " + count(c) + "  (partial data, inconsistent)");
            run(c, "TRUNCATE TABLE bus_pass");
            try { PassLoader.withBatch(c, bad, PassLoader.BATCH_SIZE); } catch (SQLException e) { System.out.println("transaction run failed: " + e.getMessage().split("\n")[0]); }
            System.out.println("transaction  -> rows left in table = " + count(c) + "  (rolled back, all-or-nothing)");
            run(c, "TRUNCATE TABLE bus_pass");
            try { PassLoader.withBatch(c, bad, 100); } catch (SQLException e) { System.out.println("transaction, batch size 100 failed in batch 6"); }
            System.out.println("transaction (batch 100) -> rows left in table = " + count(c) + "  (earlier batches also rolled back)");
        }
    }
}
