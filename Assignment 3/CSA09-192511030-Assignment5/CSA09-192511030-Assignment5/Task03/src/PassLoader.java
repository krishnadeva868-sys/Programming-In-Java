import java.sql.*;
import java.util.*;

/** Three ways to insert bus passes (B3). */
public class PassLoader {
    static final String INSERT = "INSERT INTO bus_pass (pass_id, reg_no, name, route_no, boarding, valid_till, amount) VALUES (?,?,?,?,?,?,?)";
    static final int BATCH_SIZE = 1000;

    /** 1. Statement: SQL text built for every row, auto-commit ON (one commit per row). Only safe because data is generated here. */
    static int withStatement(Connection c, List<Pass> list) throws SQLException {
        c.setAutoCommit(true);
        int n = 0;
        try (Statement st = c.createStatement()) {
            for (Pass p : list)
                n += st.executeUpdate("INSERT INTO bus_pass VALUES ('" + p.id() + "','" + p.regNo() + "','" + p.name() + "'," + p.route()
                        + ",'" + p.stop() + "','" + p.validity() + "'," + p.amount() + ")");
        }
        return n;
    }

    /** 2. PreparedStatement: one precompiled statement, executed row by row, auto-commit ON. */
    static int withPrepared(Connection c, List<Pass> list) throws SQLException {
        c.setAutoCommit(true);
        int n = 0;
        try (PreparedStatement ps = c.prepareStatement(INSERT)) {
            for (Pass p : list) { bind(ps, p); n += ps.executeUpdate(); }
        }
        return n;
    }

    /** 2b. PreparedStatement row by row inside ONE transaction (for comparison). */
    static int withPreparedTx(Connection c, List<Pass> list) throws SQLException {
        int n = 0;
        c.setAutoCommit(false);
        try (PreparedStatement ps = c.prepareStatement(INSERT)) {
            for (Pass p : list) { bind(ps, p); n += ps.executeUpdate(); }
            c.commit();
        } catch (SQLException e) { c.rollback(); throw e; }
        finally { c.setAutoCommit(true); }
        return n;
    }

    /** 3. PreparedStatement batch: batches of 1,000 rows inside one transaction. */
    static int withBatch(Connection c, List<Pass> list, int batchSize) throws SQLException {
        int n = 0, pending = 0;
        c.setAutoCommit(false);                                   // start one transaction
        // TODO 1 (completed): prepare the INSERT statement once
        try (PreparedStatement ps = c.prepareStatement(INSERT)) {
            for (Pass p : list) {
                // TODO 2 (completed): set the 7 parameters, addBatch(), and execute every batchSize rows
                bind(ps, p);
                ps.addBatch();
                if (++pending == batchSize) { n += sum(ps.executeBatch()); pending = 0; }
            }
            if (pending > 0) n += sum(ps.executeBatch());          // last, smaller batch
            // TODO 3 (completed): commit when every batch succeeded
            c.commit();
        } catch (SQLException e) {
            c.rollback();                                          // TODO 3: any failure undoes ALL batches
            throw e;
        } finally { c.setAutoCommit(true); }
        return n;
    }

    static void bind(PreparedStatement ps, Pass p) throws SQLException {
        ps.setString(1, p.id()); ps.setString(2, p.regNo()); ps.setString(3, p.name()); ps.setInt(4, p.route());
        ps.setString(5, p.stop()); ps.setDate(6, java.sql.Date.valueOf(p.validity())); ps.setDouble(7, p.amount());
    }
    static int sum(int[] r) { int s = 0; for (int x : r) s += (x == Statement.SUCCESS_NO_INFO ? 1 : x); return s; }
}
