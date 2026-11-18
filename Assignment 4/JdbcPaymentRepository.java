import java.sql.*;
import java.util.OptionalDouble;

/** JDBC implementation: parameterised SQL (no injection), one transaction, resources closed by try-with-resources. */
public class JdbcPaymentRepository implements PaymentRepository {
    private final String url, user, password;
    public JdbcPaymentRepository(String url, String user, String password) { this.url = url; this.user = user; this.password = password; }

    @Override public OptionalDouble dueAmount(String regNo) throws SQLException {
        try (Connection c = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = c.prepareStatement("SELECT due FROM fees WHERE reg_no = ?")) {
            ps.setString(1, regNo);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? OptionalDouble.of(rs.getDouble(1)) : OptionalDouble.empty(); }
        }
    }

    @Override public Receipt savePayment(String regNo, double amount) throws SQLException {
        try (Connection c = DriverManager.getConnection(url, user, password)) {
            c.setAutoCommit(false);
            try (PreparedStatement up = c.prepareStatement("UPDATE fees SET due = due - ? WHERE reg_no = ?");
                 PreparedStatement in = c.prepareStatement("INSERT INTO payments(reg_no, amount) VALUES(?, ?)", Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement q = c.prepareStatement("SELECT due FROM fees WHERE reg_no = ?")) {
                up.setDouble(1, amount); up.setString(2, regNo); up.executeUpdate();
                in.setString(1, regNo); in.setDouble(2, amount); in.executeUpdate();
                long id; try (ResultSet k = in.getGeneratedKeys()) { k.next(); id = k.getLong(1); }
                q.setString(1, regNo); double balance; try (ResultSet r = q.executeQuery()) { r.next(); balance = r.getDouble(1); }
                c.commit();
                return new Receipt(id, regNo, amount, balance);
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }
}
