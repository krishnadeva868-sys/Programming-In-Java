import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** B4: migrate the pass text file into the database (batches of 1,000, one transaction) and report invalid lines. */
public class Migrator {
    /** Returns null when the line is valid, otherwise the reason it is rejected. */
    static String validate(String line, Set<String> seen) {
        if (line.isBlank()) return "empty line";
        String[] f = line.split("\\|", -1);
        if (f.length != 7) return "wrong field count (" + f.length + " instead of 7)";
        if (f[0].isBlank() || f[0].length() > 10) return "bad pass id";
        if (!f[1].matches("\\d{9}")) return "register number is not 9 digits";
        try { if (Integer.parseInt(f[3]) <= 0) return "route must be positive"; } catch (NumberFormatException e) { return "route is not a number"; }
        try { LocalDate.parse(f[5]); } catch (Exception e) { return "invalid validity date"; }
        double amt;
        try { amt = Double.parseDouble(f[6]); } catch (NumberFormatException e) { return "amount is not numeric"; }
        if (amt <= 0) return "amount must be greater than zero";
        if (!seen.add(f[0])) return "duplicate pass id " + f[0];
        return null;
    }

    public static void main(String[] a) throws Exception {
        List<String> valid = new ArrayList<>(), rejects = new ArrayList<>();
        int lineNo = 0;
        Set<String> seen = new HashSet<>();
        try (BufferedReader r = Files.newBufferedReader(Paths.get("data/legacy_passes.txt"))) {
            String line;
            while ((line = r.readLine()) != null) {
                lineNo++;
                String why = validate(line, seen);
                if (why == null) valid.add(line); else rejects.add("line " + lineNo + ": " + why + "  <" + line + ">");
            }
        }
        System.out.println("=== Validation ===");
        System.out.println("lines read = " + lineNo + ", valid = " + valid.size() + ", rejected = " + rejects.size());
        rejects.forEach(s -> System.out.println("  REJECTED " + s));
        Files.write(Paths.get("data/rejected.txt"), rejects);

        try (Connection c = Db.open()) {
            for (String s : Files.readString(Paths.get("sql/create_table.sql")).split(";"))
                if (!s.replaceAll("--.*", "").isBlank()) c.createStatement().execute(s);
            long t0 = System.nanoTime();
            int loaded = 0, pending = 0;
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO bus_pass VALUES (?,?,?,?,?,?,?)")) {
                for (String l : valid) {
                    String[] f = l.split("\\|", -1);
                    ps.setString(1, f[0]); ps.setString(2, f[1]); ps.setString(3, f[2]); ps.setInt(4, Integer.parseInt(f[3]));
                    ps.setString(5, f[4]); ps.setDate(6, java.sql.Date.valueOf(f[5])); ps.setBigDecimal(7, new java.math.BigDecimal(f[6]));
                    ps.addBatch();
                    if (++pending == 1000) { ps.executeBatch(); loaded += pending; pending = 0; }
                }
                if (pending > 0) { ps.executeBatch(); loaded += pending; }
                c.commit();
            } catch (SQLException e) { c.rollback(); System.out.println("MIGRATION FAILED, rolled back: " + e.getMessage()); throw e; }
            double ms = (System.nanoTime() - t0) / 1e6;
            System.out.printf("%n=== Migration === loaded %d rows in %.0f ms (batch 1000, single transaction)%n", loaded, ms);
            try (ResultSet rs = c.createStatement().executeQuery("SELECT COUNT(*), MIN(pass_id), MAX(pass_id), SUM(amount) FROM bus_pass")) {
                rs.next(); System.out.println("table check: rows=" + rs.getInt(1) + " min=" + rs.getString(2) + " max=" + rs.getString(3) + " total amount=" + rs.getBigDecimal(4));
            }
            System.out.println("reconciliation: valid(" + valid.size() + ") + rejected(" + rejects.size() + ") = " + (valid.size() + rejects.size()) + " = lines read(" + lineNo + ")");

            DatabaseMetaData md = c.getMetaData();
            System.out.println("\n=== DatabaseMetaData ===");
            System.out.println("Database product : " + md.getDatabaseProductName() + " " + md.getDatabaseProductVersion());
            System.out.println("Driver           : " + md.getDriverName() + " " + md.getDriverVersion());
            System.out.println("JDBC URL         : " + md.getURL());
            System.out.print("Available tables : ");
            try (ResultSet t = md.getTables(c.getCatalog(), null, "%", new String[]{"TABLE"})) { while (t.next()) System.out.print(t.getString("TABLE_NAME") + " "); }
            System.out.println();
        }
    }
}
