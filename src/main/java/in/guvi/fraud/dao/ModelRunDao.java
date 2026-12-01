package in.guvi.fraud.dao;

import in.guvi.fraud.db.Database;
import in.guvi.fraud.model.ModelRun;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ModelRunDao {

    public ModelRun save(ModelRun run) throws SQLException {
        String sql = """
            INSERT INTO model_runs(
                trained_by, seed_rows, feedback_rows, accuracy,
                fraud_precision, fraud_recall, fraud_f1, auc, tp, fp, tn, fn
            ) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, run.trainedBy);
            ps.setInt(2, run.seedRows);
            ps.setInt(3, run.feedbackRows);
            ps.setDouble(4, run.accuracy);
            ps.setDouble(5, run.fraudPrecision);
            ps.setDouble(6, run.fraudRecall);
            ps.setDouble(7, run.fraudF1);
            ps.setDouble(8, run.auc);
            ps.setInt(9, run.tp);
            ps.setInt(10, run.fp);
            ps.setInt(11, run.tn);
            ps.setInt(12, run.fn);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    run.id = keys.getLong(1);
                }
            }
        }
        return latest();
    }

    public ModelRun latest() throws SQLException {
        List<ModelRun> list = listRecent(1);
        return list.isEmpty() ? null : list.get(0);
    }

    public List<ModelRun> listRecent(int limit) throws SQLException {
        List<ModelRun> runs = new ArrayList<>();
        String sql = """
            SELECT id, trained_at, trained_by, seed_rows, feedback_rows,
                   accuracy, fraud_precision, fraud_recall, fraud_f1, auc, tp, fp, tn, fn
            FROM model_runs ORDER BY id DESC LIMIT ?
            """;
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ModelRun r = new ModelRun();
                    r.id = rs.getLong("id");
                    Timestamp ts = rs.getTimestamp("trained_at");
                    r.trainedAt = ts == null ? null : ts.toLocalDateTime();
                    r.trainedBy = rs.getString("trained_by");
                    r.seedRows = rs.getInt("seed_rows");
                    r.feedbackRows = rs.getInt("feedback_rows");
                    r.accuracy = rs.getDouble("accuracy");
                    r.fraudPrecision = rs.getDouble("fraud_precision");
                    r.fraudRecall = rs.getDouble("fraud_recall");
                    r.fraudF1 = rs.getDouble("fraud_f1");
                    r.auc = rs.getDouble("auc");
                    r.tp = rs.getInt("tp");
                    r.fp = rs.getInt("fp");
                    r.tn = rs.getInt("tn");
                    r.fn = rs.getInt("fn");
                    runs.add(r);
                }
            }
        }
        return runs;
    }
}
