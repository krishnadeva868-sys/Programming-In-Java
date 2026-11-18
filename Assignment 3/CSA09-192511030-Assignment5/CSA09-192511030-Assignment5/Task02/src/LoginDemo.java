import java.sql.*;

/** B2: unsafe string-concatenated login versus PreparedStatement login. */
public class LoginDemo {
    static boolean unsafeLogin(Connection c, String u, String p) {
        String sql = "SELECT * FROM users WHERE username='" + u + "' AND password='" + p + "'";
        System.out.println("    SQL sent : " + sql);
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) { return rs.next(); }
        catch (SQLException e) { System.out.println("    SQL error: " + e.getMessage().split("\n")[0]); return false; }
    }
    static boolean safeLogin(Connection c, String u, String p) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE username=? AND password=?")) {
            ps.setString(1, u); ps.setString(2, p);
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }
    public static void main(String[] a) throws Exception {
        try (Connection c = Db.open()) {
            for (String s : new String(LoginDemo.class.getResourceAsStream("/users.sql") == null
                    ? java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("sql/users.sql"))
                    : LoginDemo.class.getResourceAsStream("/users.sql").readAllBytes()).split(";"))
                if (!s.replaceAll("--.*", "").isBlank()) c.createStatement().execute(s);
            String[][] tests = {
                {"1 valid login",            "admin",          "admin123"},
                {"2 wrong password",         "admin",          "wrong"},
                {"3 comment injection",      "admin' -- ",     "anything"},
                {"4 always-true injection",  "' OR '1'='1",    "' OR '1'='1"},
                {"5 password-only injection","student",        "x' OR '1'='1"},
                {"6 quote in a real name",   "o'brien",        "pw"},
            };
            System.out.printf("%-28s %-10s %-10s%n", "Test (user | password)", "UNSAFE", "PREPARED");
            for (String[] t : tests) {
                System.out.println("[" + t[0] + "]  user=" + t[1] + "  password=" + t[2]);
                boolean u = unsafeLogin(c, t[1], t[2]);
                boolean s = safeLogin(c, t[1], t[2]);
                System.out.printf("    result   : UNSAFE=%s | PREPARED=%s%n", u ? "ACCEPTED" : "rejected", s ? "ACCEPTED" : "rejected");
            }
        }
    }
}
