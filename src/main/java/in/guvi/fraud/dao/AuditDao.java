package in.guvi.fraud.dao;

import in.guvi.fraud.db.Database;
import in.guvi.fraud.model.AuditEntry;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditDao {

    public void log(String actor, String action, String detail) {
        String safeActor = truncate(actor, 40);
        String safeAction = truncate(action, 40);
        String safeDetail = truncate(detail, 500);
        String sql = "INSERT INTO audit_log(actor, action, detail) VALUES(?, ?, ?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, safeActor);
            ps.setString(2, safeAction);
            ps.setString(3, safeDetail);
            ps.executeUpdate();
        } catch (SQLException e) {
            // Audit failure should not mask primary operation, but log to stderr for diagnostics
            System.err.println("Audit log error: " + e.getMessage());
        }
    }

    public List<AuditEntry> list(int limit, int offset) throws SQLException {
        List<AuditEntry> rows = new ArrayList<>();
        String sql = "SELECT id, actor, action, detail, created_at FROM audit_log ORDER BY id DESC LIMIT ? OFFSET ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    AuditEntry e = new AuditEntry();
                    e.id = rs.getLong("id");
                    e.actor = rs.getString("actor");
                    e.action = rs.getString("action");
                    e.detail = rs.getString("detail");
                    Timestamp ts = rs.getTimestamp("created_at");
                    e.createdAt = ts == null ? null : ts.toLocalDateTime();
                    rows.add(e);
                }
            }
        }
        return rows;
    }

    public long count() throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM audit_log")) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }

    private String truncate(String val, int max) {
        if (val == null) return "";
        return val.length() <= max ? val : val.substring(0, max);
    }
}
