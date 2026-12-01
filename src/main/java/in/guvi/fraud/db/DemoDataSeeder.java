package in.guvi.fraud.db;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.Random;

/**
 * Seeds ~60 realistic demonstration transactions across the past 14 days when the table is empty
 * so dashboards and charts render meaningfully on first launch.
 */
public final class DemoDataSeeder {
    private static final String[] NORMAL_LOCATIONS = {
            "Delhi", "Mumbai", "Bengaluru", "Chennai", "Kolkata", "Hyderabad", "Pune", "Greater Noida"
    };
    private static final String[] HIGH_LOCATIONS = {
            "Unknown / VPN", "High-risk region (demo)"
    };
    private static final String[] NORMAL_METHODS = {
            "UPI", "Credit Card", "Debit Card", "Net Banking"
    };
    private static final String[] RISKY_METHODS = {
            "Unverified Wallet", "Gift Card"
    };

    private DemoDataSeeder() {}

    public static void seedIfEmpty() throws SQLException {
        try (Connection c = Database.getConnection()) {
            try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM transactions")) {
                if (rs.next() && rs.getLong(1) > 0) {
                    return;
                }
            }

            Long demoUserId = findDemoUserId(c);
            Random rng = new Random(42L);
            LocalDateTime now = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);

            String sql = """
                INSERT INTO transactions(
                    user_id, customer_id, amount, payment_method, location, created_at,
                    risk_score, decision, explanation, recent_count, ml_probability,
                    amount_ratio, night, new_location, reviewed, review_note,
                    review_outcome, reviewed_by, reviewed_at
                ) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

            try (PreparedStatement ps = c.prepareStatement(sql)) {
                for (int i = 0; i < 60; i++) {
                    int daysAgo = (i * 14) / 60;
                    int hour = (i % 5 == 0) ? (1 + rng.nextInt(4)) : (9 + rng.nextInt(13));
                    LocalDateTime ts = now.minusDays(13 - daysAgo).withHour(hour).withMinute(rng.nextInt(60));
                    boolean isDemoCustomer = (i % 3 == 0);
                    String customerId = isDemoCustomer ? "CUST-1001" : (i % 3 == 1 ? "CUST-1002" : "CUST-1003");
                    Long uid = isDemoCustomer ? demoUserId : null;

                    int scenario = i % 10;
                    BigDecimal amount;
                    String method;
                    String location;
                    int recent;
                    double mlProb;
                    int score;
                    String decision;
                    String explanation;
                    boolean night = hour < 6 || hour >= 23;
                    boolean newLoc = scenario >= 7;

                    if (scenario <= 5) {
                        amount = BigDecimal.valueOf(250 + rng.nextInt(8500));
                        method = NORMAL_METHODS[rng.nextInt(NORMAL_METHODS.length)];
                        location = NORMAL_LOCATIONS[rng.nextInt(NORMAL_LOCATIONS.length)];
                        recent = rng.nextInt(2);
                        mlProb = 0.04 + rng.nextDouble() * 0.14;
                        score = (int) Math.round(mlProb * 100);
                        decision = "APPROVED";
                        explanation = "No configured risk indicators detected; ML fraud probability " + Math.round(mlProb * 100) + "%";
                    } else if (scenario <= 7) {
                        amount = BigDecimal.valueOf(18000 + rng.nextInt(22000));
                        method = scenario == 7 ? RISKY_METHODS[rng.nextInt(RISKY_METHODS.length)] : NORMAL_METHODS[rng.nextInt(NORMAL_METHODS.length)];
                        location = NORMAL_LOCATIONS[rng.nextInt(NORMAL_LOCATIONS.length)];
                        recent = 1 + rng.nextInt(2);
                        mlProb = 0.36 + rng.nextDouble() * 0.18;
                        score = Math.max(35, (int) Math.round(mlProb * 100));
                        decision = "CHECK";
                        explanation = (scenario == 7 ? "Payment method requires verification; " : "Elevated amount; ")
                                + "ML fraud probability " + Math.round(mlProb * 100) + "%";
                    } else {
                        amount = BigDecimal.valueOf(52000 + rng.nextInt(68000));
                        method = RISKY_METHODS[rng.nextInt(RISKY_METHODS.length)];
                        location = HIGH_LOCATIONS[rng.nextInt(HIGH_LOCATIONS.length)];
                        recent = 3 + rng.nextInt(3);
                        mlProb = 0.72 + rng.nextDouble() * 0.24;
                        score = Math.min(99, Math.max(68, (int) Math.round(mlProb * 100)));
                        decision = "REVIEW";
                        explanation = "Very large amount; High-risk/unknown location; Payment method requires verification; Repeated activity in one hour; ML fraud probability "
                                + Math.round(mlProb * 100) + "%";
                    }

                    boolean reviewed = (!"APPROVED".equals(decision)) && (i % 2 == 0);
                    String outcome = reviewed ? ("REVIEW".equals(decision) ? "FRAUD" : "LEGITIMATE") : null;
                    String note = reviewed ? ("FRAUD".equals(outcome) ? "Confirmed anomalous pattern (demo seed)" : "Verified with customer (demo seed)") : "";

                    if (uid != null) ps.setLong(1, uid); else ps.setNull(1, Types.BIGINT);
                    ps.setString(2, customerId);
                    ps.setBigDecimal(3, amount);
                    ps.setString(4, method);
                    ps.setString(5, location);
                    ps.setTimestamp(6, Timestamp.valueOf(ts));
                    ps.setInt(7, score);
                    ps.setString(8, decision);
                    ps.setString(9, explanation);
                    ps.setInt(10, recent);
                    ps.setDouble(11, mlProb);
                    ps.setDouble(12, Math.max(0.5, amount.doubleValue() / 5000.0));
                    ps.setBoolean(13, night);
                    ps.setBoolean(14, newLoc);
                    ps.setBoolean(15, reviewed);
                    ps.setString(16, note);
                    if (outcome != null) ps.setString(17, outcome); else ps.setNull(17, Types.VARCHAR);
                    if (reviewed) ps.setString(18, "admin"); else ps.setNull(18, Types.VARCHAR);
                    if (reviewed) ps.setTimestamp(19, Timestamp.valueOf(ts.plusHours(1))); else ps.setNull(19, Types.TIMESTAMP);
                    ps.addBatch();
                }
                ps.executeBatch();
            }
        }
    }

    private static Long findDemoUserId(Connection c) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM users WHERE username='user'")) {
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }
}
