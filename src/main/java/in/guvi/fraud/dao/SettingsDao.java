package in.guvi.fraud.dao;

import in.guvi.fraud.db.Database;

import java.sql.*;

public class SettingsDao {

    public int getInt(String key, int defaultValue) throws SQLException {
        String sql = "SELECT setting_value FROM settings WHERE setting_key = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Integer.parseInt(rs.getString(1)) : defaultValue;
            }
        }
    }

    public void setInt(String key, int value) throws SQLException {
        String sql = "MERGE INTO settings KEY(setting_key) VALUES(?, ?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, String.valueOf(value));
            ps.executeUpdate();
        }
    }
}
