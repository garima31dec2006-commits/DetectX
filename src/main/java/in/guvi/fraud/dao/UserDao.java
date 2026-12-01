package in.guvi.fraud.dao;

import in.guvi.fraud.db.Database;
import in.guvi.fraud.model.User;

import java.sql.*;

public class UserDao {

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, full_name, password_hash, role, customer_id, created_at FROM users WHERE LOWER(username) = LOWER(?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public User findById(long id) throws SQLException {
        String sql = "SELECT id, username, full_name, password_hash, role, customer_id, created_at FROM users WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public User createUser(String username, String fullName, String passwordHash, String role, String customerId) throws SQLException {
        String sql = "INSERT INTO users(username, full_name, password_hash, role, customer_id) VALUES(?, ?, ?, ?, ?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, fullName);
            ps.setString(3, passwordHash);
            ps.setString(4, role);
            if (customerId != null) {
                ps.setString(5, customerId);
            } else {
                ps.setNull(5, Types.VARCHAR);
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return findById(keys.getLong(1));
                }
            }
        }
        return findByUsername(username);
    }

    /** Generates a unique sequential customer ID like CUST-1004 for newly registered users. */
    public String nextCustomerId() throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM users")) {
            long count = rs.next() ? rs.getLong(1) : 0;
            return "CUST-" + (1000 + count + 1);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getLong("id");
        u.username = rs.getString("username");
        u.fullName = rs.getString("full_name");
        u.passwordHash = rs.getString("password_hash");
        u.role = rs.getString("role");
        u.customerId = rs.getString("customer_id");
        Timestamp ts = rs.getTimestamp("created_at");
        u.createdAt = ts == null ? null : ts.toLocalDateTime();
        return u;
    }
}
