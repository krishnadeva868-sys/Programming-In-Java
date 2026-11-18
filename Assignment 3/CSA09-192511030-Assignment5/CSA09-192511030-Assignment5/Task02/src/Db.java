import java.sql.*;

/** Connection helper for the LOCAL TEST database only. Override with env DB_URL / DB_USER / DB_PASS. */
public class Db {
    static final String URL  = System.getenv().getOrDefault("DB_URL",  "jdbc:mariadb://localhost:3306/buspass_test");
    static final String USER = System.getenv().getOrDefault("DB_USER", "bususer");
    static final String PASS = System.getenv().getOrDefault("DB_PASS", "buspass123");
    static Connection open() throws SQLException { return DriverManager.getConnection(URL, USER, PASS); }
}
