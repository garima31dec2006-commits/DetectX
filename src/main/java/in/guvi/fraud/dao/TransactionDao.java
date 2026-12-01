package in.guvi.fraud.dao;

import in.guvi.fraud.db.Database;
import in.guvi.fraud.model.Transaction;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * JDBC DAO for transactions using parameterized queries and H2 connection pooling.
 */
public class TransactionDao {

    public long save(Transaction t) throws SQLException {
        String sql = """
            INSERT INTO transactions(
                user_id, customer_id, amount, payment_method, location, created_at,
                risk_score, decision, explanation, recent_count, ml_probability,
                amount_ratio, night, new_location
            ) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (t.userId != null) p.setLong(1, t.userId); else p.setNull(1, Types.BIGINT);
            p.setString(2, t.customerId);
            p.setBigDecimal(3, t.amount);
            p.setString(4, t.paymentMethod);
            p.setString(5, t.location);
            p.setTimestamp(6, Timestamp.valueOf(t.createdAt));
            p.setInt(7, t.riskScore);
            p.setString(8, t.decision);
            p.setString(9, t.explanation);
            p.setInt(10, t.recentCount);
            p.setDouble(11, t.mlProbability);
            p.setDouble(12, t.amountRatio);
            p.setBoolean(13, t.night);
            p.setBoolean(14, t.newLocation);
            p.executeUpdate();
            try (ResultSet keys = p.getGeneratedKeys()) {
                if (keys.next()) {
                    t.id = keys.getLong(1);
                }
            }
            return t.id;
        }
    }

    public Transaction findById(long id) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, id);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Transaction findByIdForOwner(long id, long userId, String customerId) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE id = ? AND (user_id = ? OR customer_id = ?)";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, id);
            p.setLong(2, userId);
            p.setString(3, customerId == null ? "" : customerId);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Transaction> listByUser(long userId, String customerId, int limit) throws SQLException {
        String sql = """
            SELECT * FROM transactions
            WHERE user_id = ? OR customer_id = ?
            ORDER BY id DESC LIMIT ?
            """;
        List<Transaction> rows = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setLong(1, userId);
            p.setString(2, customerId == null ? "" : customerId);
            p.setInt(3, limit);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapRow(rs));
                }
            }
        }
        return rows;
    }

    public List<Transaction> listFlagged(int limit) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE decision <> 'APPROVED' ORDER BY id DESC LIMIT ?";
        List<Transaction> rows = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, limit);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapRow(rs));
                }
            }
        }
        return rows;
    }

    public int recent(String customerId, LocalDateTime time) throws SQLException {
        String sql = "SELECT COUNT(*) FROM transactions WHERE customer_id = ? AND created_at >= ? AND created_at < ?";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, customerId);
            p.setTimestamp(2, Timestamp.valueOf(time.minusHours(1)));
            p.setTimestamp(3, Timestamp.valueOf(time));
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getInt(1) : 0;
            }
        }
    }

    public double averageAmountForCustomer(String customerId) throws SQLException {
        String sql = "SELECT AVG(CAST(amount AS DOUBLE)) FROM transactions WHERE customer_id = ?";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, customerId);
            try (ResultSet r = p.executeQuery()) {
                if (r.next()) {
                    double avg = r.getDouble(1);
                    return r.wasNull() ? 0.0 : avg;
                }
                return 0.0;
            }
        }
    }

    public boolean hasVisitedLocation(String customerId, String location) throws SQLException {
        String sql = "SELECT 1 FROM transactions WHERE customer_id = ? AND location = ? LIMIT 1";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, customerId);
            p.setString(2, location);
            try (ResultSet r = p.executeQuery()) {
                return r.next();
            }
        }
    }

    public List<Transaction> listReviewedLabeled() throws SQLException {
        String sql = "SELECT * FROM transactions WHERE reviewed = TRUE AND review_outcome IN ('FRAUD', 'LEGITIMATE') ORDER BY id ASC";
        List<Transaction> rows = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                rows.add(mapRow(rs));
            }
        }
        return rows;
    }

    public long countAll() throws SQLException {
        return singleLongQuery("SELECT COUNT(*) FROM transactions");
    }

    public long countFlagged() throws SQLException {
        return singleLongQuery("SELECT COUNT(*) FROM transactions WHERE decision <> 'APPROVED'");
    }

    public long countReviewed() throws SQLException {
        return singleLongQuery("SELECT COUNT(*) FROM transactions WHERE reviewed = TRUE");
    }

    public long countUnreviewedFlagged() throws SQLException {
        return singleLongQuery("SELECT COUNT(*) FROM transactions WHERE decision <> 'APPROVED' AND reviewed = FALSE");
    }

    public long countByDecision(String decision) throws SQLException {
        String sql = "SELECT COUNT(*) FROM transactions WHERE decision = ?";
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, decision);
            try (ResultSet r = p.executeQuery()) {
                return r.next() ? r.getLong(1) : 0;
            }
        }
    }

    public void review(long id, String outcome, String note, String reviewedBy) throws SQLException {
        String sql = """
            UPDATE transactions
            SET reviewed = TRUE, review_outcome = ?, review_note = ?, reviewed_by = ?, reviewed_at = ?
            WHERE id = ?
            """;
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, outcome);
            p.setString(2, note);
            p.setString(3, reviewedBy);
            p.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now()));
            p.setLong(5, id);
            p.executeUpdate();
        }
    }

    public List<Transaction> search(String query, String decision, String reviewFilter, int limit, int offset) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM transactions WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendSearchFilters(sql, params, query, decision, reviewFilter);
        sql.append(" ORDER BY id DESC LIMIT ? OFFSET ?");
        params.add(limit);
        params.add(offset);

        List<Transaction> rows = new ArrayList<>();
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql.toString())) {
            bindParams(p, params);
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapRow(rs));
                }
            }
        }
        return rows;
    }

    public long countSearch(String query, String decision, String reviewFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM transactions WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendSearchFilters(sql, params, query, decision, reviewFilter);

        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql.toString())) {
            bindParams(p, params);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        }
    }

    public long[] findAdjacentIds(long currentId) throws SQLException {
        Long newerId = null;
        Long olderId = null;
        try (Connection c = Database.getConnection()) {
            try (PreparedStatement p = c.prepareStatement("SELECT MIN(id) FROM transactions WHERE id > ?")) {
                p.setLong(1, currentId);
                try (ResultSet rs = p.executeQuery()) {
                    if (rs.next()) {
                        long v = rs.getLong(1);
                        if (!rs.wasNull()) newerId = v;
                    }
                }
            }
            try (PreparedStatement p = c.prepareStatement("SELECT MAX(id) FROM transactions WHERE id < ?")) {
                p.setLong(1, currentId);
                try (ResultSet rs = p.executeQuery()) {
                    if (rs.next()) {
                        long v = rs.getLong(1);
                        if (!rs.wasNull()) olderId = v;
                    }
                }
            }
        }
        return new long[] { newerId == null ? -1 : newerId, olderId == null ? -1 : olderId };
    }

    public List<Map<String, Object>> dailyTrend(int days) throws SQLException {
        LocalDate start = LocalDate.now().minusDays(days - 1L);
        Map<LocalDate, long[]> buckets = new LinkedHashMap<>();
        for (int i = 0; i < days; i++) {
            buckets.put(start.plusDays(i), new long[] { 0L, 0L });
        }
        String sql = """
            SELECT CAST(created_at AS DATE) AS d,
                   COUNT(*) AS total_cnt,
                   SUM(CASE WHEN decision <> 'APPROVED' THEN 1 ELSE 0 END) AS flagged_cnt
            FROM transactions
            WHERE created_at >= ?
            GROUP BY CAST(created_at AS DATE)
            ORDER BY d ASC
            """;
        try (Connection c = Database.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setTimestamp(1, Timestamp.valueOf(start.atStartOfDay()));
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    LocalDate day = rs.getDate("d").toLocalDate();
                    if (buckets.containsKey(day)) {
                        buckets.put(day, new long[] { rs.getLong("total_cnt"), rs.getLong("flagged_cnt") });
                    }
                }
            }
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<LocalDate, long[]> e : buckets.entrySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", e.getKey().toString());
            item.put("total", e.getValue()[0]);
            item.put("flagged", e.getValue()[1]);
            result.add(item);
        }
        return result;
    }

    public List<Map<String, Object>> paymentMethodStats() throws SQLException {
        String sql = """
            SELECT payment_method,
                   COUNT(*) AS total_cnt,
                   SUM(CASE WHEN decision <> 'APPROVED' THEN 1 ELSE 0 END) AS flagged_cnt,
                   AVG(CAST(risk_score AS DOUBLE)) AS avg_risk
            FROM transactions
            GROUP BY payment_method
            ORDER BY total_cnt DESC
            """;
        List<Map<String, Object>> result = new ArrayList<>();
        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("method", rs.getString("payment_method"));
                item.put("total", rs.getLong("total_cnt"));
                item.put("flagged", rs.getLong("flagged_cnt"));
                item.put("avgRisk", Math.round(rs.getDouble("avg_risk") * 10.0) / 10.0);
                result.add(item);
            }
        }
        return result;
    }

    private void appendSearchFilters(StringBuilder sql, List<Object> params,
                                     String query, String decision, String reviewFilter) {
        if (query != null && !query.isBlank()) {
            String like = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            sql.append(" AND (LOWER(customer_id) LIKE ? OR LOWER(location) LIKE ? OR LOWER(payment_method) LIKE ? OR LOWER(review_note) LIKE ?)");
            params.add(like);
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (decision != null && !decision.isBlank() && !"ALL".equalsIgnoreCase(decision)) {
            if ("FLAGGED".equalsIgnoreCase(decision)) {
                sql.append(" AND decision <> 'APPROVED'");
            } else {
                sql.append(" AND decision = ?");
                params.add(decision.toUpperCase(Locale.ROOT));
            }
        }
        if (reviewFilter != null && !reviewFilter.isBlank() && !"ALL".equalsIgnoreCase(reviewFilter)) {
            switch (reviewFilter.toUpperCase(Locale.ROOT)) {
                case "UNREVIEWED" -> sql.append(" AND reviewed = FALSE");
                case "REVIEWED" -> sql.append(" AND reviewed = TRUE");
                case "FRAUD" -> sql.append(" AND review_outcome = 'FRAUD'");
                case "LEGITIMATE" -> sql.append(" AND review_outcome = 'LEGITIMATE'");
                default -> { /* ignore unknown filter */ }
            }
        }
    }

    private void bindParams(PreparedStatement p, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            Object v = params.get(i);
            if (v instanceof Integer iv) {
                p.setInt(i + 1, iv);
            } else {
                p.setString(i + 1, String.valueOf(v));
            }
        }
    }

    private long singleLongQuery(String sql) throws SQLException {
        try (Connection c = Database.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery(sql)) {
            return r.next() ? r.getLong(1) : 0;
        }
    }

    private Transaction mapRow(ResultSet r) throws SQLException {
        Transaction t = new Transaction();
        t.id = r.getLong("id");
        long uid = r.getLong("user_id");
        t.userId = r.wasNull() ? null : uid;
        t.customerId = r.getString("customer_id");
        t.amount = r.getBigDecimal("amount");
        t.paymentMethod = r.getString("payment_method");
        t.location = r.getString("location");
        Timestamp created = r.getTimestamp("created_at");
        t.createdAt = created == null ? null : created.toLocalDateTime();
        t.riskScore = r.getInt("risk_score");
        t.decision = r.getString("decision");
        t.explanation = r.getString("explanation");
        t.recentCount = r.getInt("recent_count");
        t.mlProbability = r.getDouble("ml_probability");
        t.amountRatio = r.getDouble("amount_ratio");
        t.night = r.getBoolean("night");
        t.newLocation = r.getBoolean("new_location");
        t.reviewed = r.getBoolean("reviewed");
        t.reviewNote = r.getString("review_note");
        t.reviewOutcome = r.getString("review_outcome");
        t.reviewedBy = r.getString("reviewed_by");
        Timestamp reviewedTs = r.getTimestamp("reviewed_at");
        t.reviewedAt = reviewedTs == null ? null : reviewedTs.toLocalDateTime();
        return t;
    }
}
