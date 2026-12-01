package in.guvi.fraud.service;

import in.guvi.fraud.dao.LocationDao;
import in.guvi.fraud.dao.SettingsDao;
import in.guvi.fraud.dao.TransactionDao;
import in.guvi.fraud.model.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Evaluates transaction fraud risk using ML probability and deterministic rule checks.
 */
public class DetectionService {
    private final TransactionDao txDao;
    private final MlFraudModel model;
    private final SettingsDao settingsDao;
    private final LocationDao locationDao;

    public DetectionService(TransactionDao txDao, MlFraudModel model) {
        this(txDao, model, new SettingsDao(), new LocationDao());
    }

    public DetectionService(TransactionDao txDao, MlFraudModel model, SettingsDao settingsDao, LocationDao locationDao) {
        this.txDao = txDao;
        this.model = model;
        this.settingsDao = settingsDao;
        this.locationDao = locationDao;
    }

    public void evaluate(Transaction t) throws Exception {
        t.createdAt = LocalDateTime.now();
        int n = txDao.recent(t.customerId, t.createdAt);
        t.recentCount = n;

        boolean highRiskLoc = locationDao.isHighRisk(t.location)
                || t.location.toLowerCase(Locale.ROOT).contains("high-risk")
                || t.location.toLowerCase(Locale.ROOT).contains("unknown");
        int h = highRiskLoc ? 1 : 0;

        String m = t.paymentMethod.toLowerCase(Locale.ROOT);
        int u = (m.contains("unverified") || m.contains("gift")) ? 1 : 0;

        double prob = model.probability(t.amount.doubleValue(), h, u, n);
        t.mlProbability = prob;

        int score = (int) Math.round(prob * 100);
        List<String> why = new ArrayList<>();
        if (t.amount.compareTo(new BigDecimal("50000")) >= 0) {
            score = Math.max(score, 35);
            why.add("Very large amount");
        } else if (t.amount.compareTo(new BigDecimal("20000")) >= 0) {
            score = Math.max(score, 25);
            why.add("Elevated amount");
        }
        if (h == 1) {
            score = Math.max(score, 35);
            why.add("High-risk/unknown location");
        }
        if (u == 1) {
            score = Math.max(score, 30);
            why.add("Payment method requires verification");
        }
        if (n >= 3) {
            score = Math.max(score, 35);
            why.add("Repeated activity in one hour");
        }
        if (why.isEmpty()) {
            why.add("No configured risk indicators detected");
        }
        t.riskScore = Math.min(score, 100);

        int check = settingsDao.getInt("check", 30);
        int review = settingsDao.getInt("review", 60);
        t.decision = t.riskScore >= review ? "REVIEW" : t.riskScore >= check ? "CHECK" : "APPROVED";
        t.explanation = String.join("; ", why) + "; ML fraud probability " + String.format(Locale.US, "%.0f%%", prob * 100);
    }
}
