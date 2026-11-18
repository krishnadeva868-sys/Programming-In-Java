import java.sql.*;

/** Connection helper for the LOCAL TEST database only. Override with env DB_URL / DB_USER / DB_PASS. */
public class Db {
    static final String URL  = System.getenv().getOrDefault("DB_URL",  "jdbc:mariadb://localhost:3306/buspass_test");
    static final String USER = System.getenv().getOrDefault("DB_USER", "bususer");
    static final String PASS = System.getenv().getOrDefault("DB_PASS", "buspass123");
    static Connection open() throws SQLException {
        Connection c = DriverManager.getConnection(URL, USER, PASS);
        try (Statement s = c.createStatement()) { s.execute("SET SESSION sql_mode='STRICT_ALL_TABLES'"); } // reject bad values instead of truncating
        return c;
    }
}
