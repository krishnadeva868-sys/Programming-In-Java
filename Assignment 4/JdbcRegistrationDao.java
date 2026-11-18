import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** MySQL implementation (needs MySQL Connector/J on the class path). Parameterised SQL only; every resource is closed. */
public class JdbcRegistrationDao implements RegistrationDao {
    private final String url, user, password;
    public JdbcRegistrationDao(String url, String user, String password) { this.url = url; this.user = user; this.password = password; }
    private Connection open() throws SQLException { return DriverManager.getConnection(url, user, password); }

    @Override public List<EventInfo> events() throws SQLException {
        try (Connection c = open(); Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT id, name FROM events ORDER BY id")) {
            List<EventInfo> l = new ArrayList<>(); while (rs.next()) l.add(new EventInfo(rs.getInt(1), rs.getString(2))); return l;
        }
    }

    @Override public void insert(String regNo, String name, String email, int eventId) throws SQLException, DuplicateRegistrationException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement("INSERT INTO registrations(reg_no, name, email, event_id) VALUES(?,?,?,?)")) {
            ps.setString(1, regNo); ps.setString(2, name); ps.setString(3, email); ps.setInt(4, eventId); ps.executeUpdate();
        } catch (SQLIntegrityConstraintViolationException dup) {                       // UNIQUE(reg_no, event_id)
            throw new DuplicateRegistrationException("Student " + regNo + " is already registered for this event.");
        }
    }

    @Override public List<Registration> find(int eventId, int limit, int offset) throws SQLException {
        String sql = "SELECT r.id, r.reg_no, r.name, r.email, r.event_id, e.name, r.registered_at FROM registrations r "
                   + "JOIN events e ON e.id = r.event_id WHERE (? = 0 OR r.event_id = ?) ORDER BY r.id LIMIT ? OFFSET ?";
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, eventId); ps.setInt(2, eventId); ps.setInt(3, limit); ps.setInt(4, offset);
            try (ResultSet rs = ps.executeQuery()) {
                List<Registration> l = new ArrayList<>();
                while (rs.next()) l.add(new Registration(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4), rs.getInt(5), rs.getString(6), rs.getString(7)));
                return l;
            }
        }
    }

    @Override public long count(int eventId) throws SQLException {
        try (Connection c = open(); PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM registrations WHERE (? = 0 OR event_id = ?)")) {
            ps.setInt(1, eventId); ps.setInt(2, eventId);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getLong(1); }
        }
    }
}
