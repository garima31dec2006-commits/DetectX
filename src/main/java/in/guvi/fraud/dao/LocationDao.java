package in.guvi.fraud.dao;

import in.guvi.fraud.db.Database;
import in.guvi.fraud.model.LocationInfo;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class LocationDao {

    public List<LocationInfo> listAll() throws SQLException {
        List<LocationInfo> list = new ArrayList<>();
        String sql = "SELECT name, risk_tier FROM locations ORDER BY risk_tier ASC, name ASC";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new LocationInfo(rs.getString("name"), rs.getString("risk_tier")));
            }
        }
        return list;
    }

    public LocationInfo findByName(String name) throws SQLException {
        String sql = "SELECT name, risk_tier FROM locations WHERE name = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? new LocationInfo(rs.getString("name"), rs.getString("risk_tier")) : null;
            }
        }
    }

    public boolean isHighRisk(String name) throws SQLException {
        LocationInfo info = findByName(name);
        return info != null && info.isHighRisk();
    }

    public void upsert(String name, String riskTier) throws SQLException {
        String sql = "MERGE INTO locations KEY(name) VALUES(?, ?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, riskTier);
            ps.executeUpdate();
        }
    }

    public void delete(String name) throws SQLException {
        String sql = "DELETE FROM locations WHERE name = ?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.executeUpdate();
        }
    }

    public long count() throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM locations")) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }
}
