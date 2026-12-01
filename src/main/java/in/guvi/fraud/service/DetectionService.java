package in.guvi.fraud.service;

import in.guvi.fraud.dao.LocationDao;
import in.guvi.fraud.dao.SettingsDao;
import in.guvi.fraud.dao.TransactionDao;
import in.guvi.fraud.model.Transaction;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * Orchestrates feature extraction, ML probability inference, deterministic rule evaluation,
 * and threshold-based decision assignment.
 */
public class DetectionService {
    private final TransactionDao txDao;
    private final MlFraudModel model;
    private final SettingsDao settingsDao;
    private final LocationDao locationDao;
    private final RuleEngine ruleEngine;

    public DetectionService(TransactionDao txDao, MlFraudModel model) {
        this(txDao, model, new SettingsDao(), new LocationDao(), new RuleEngine());
    }

    public DetectionService(TransactionDao txDao, MlFraudModel model,
                            SettingsDao settingsDao, LocationDao locationDao) {
        this(txDao, model, settingsDao, locationDao, new RuleEngine());
    }

    public DetectionService(TransactionDao txDao, MlFraudModel model,
                            SettingsDao settingsDao, LocationDao locationDao, RuleEngine ruleEngine) {
        this.txDao = txDao;
        this.model = model;
        this.settingsDao = settingsDao;
        this.locationDao = locationDao;
        this.ruleEngine = ruleEngine;
    }

    public void evaluate(Transaction t) throws Exception {
        if (t.createdAt == null) {
            t.createdAt = LocalDateTime.now();
        }
        int recent = txDao.recent(t.customerId, t.createdAt);
        t.recentCount = recent;

        double avg = txDao.averageAmountForCustomer(t.customerId);
        double amountRatio = avg > 0.0 ? Math.round((t.amount.doubleValue() / avg) * 100.0) / 100.0 : 1.0;
        t.amountRatio = amountRatio;

        int hour = t.createdAt.getHour();
        boolean night = hour >= 23 || hour < 6;
        t.night = night;

        boolean newLocation = avg > 0.0 && !txDao.hasVisitedLocation(t.customerId, t.location);
        t.newLocation = newLocation;

        boolean highRiskLoc = locationDao.isHighRisk(t.location);
        String pmLower = t.paymentMethod.toLowerCase(Locale.ROOT);
        boolean unverifiedPm = pmLower.contains("unverified") || pmLower.contains("gift");

        double prob = model.probability(
                t.amount.doubleValue(),
                highRiskLoc ? 1 : 0,
                unverifiedPm ? 1 : 0,
                recent,
                amountRatio,
                night ? 1 : 0,
                newLocation ? 1 : 0
        );
        t.mlProbability = prob;

        int mlScore = (int) Math.round(prob * 100.0);
        RuleEngine.RuleResult ruleResult = ruleEngine.evaluate(
                t.amount, highRiskLoc, unverifiedPm, recent, amountRatio, night, newLocation
        );

        t.riskScore = Math.min(Math.max(mlScore, ruleResult.ruleScore()), 100);

        int check = settingsDao.getInt("check", 30);
        int review = settingsDao.getInt("review", 60);
        t.decision = t.riskScore >= review ? "REVIEW" : t.riskScore >= check ? "CHECK" : "APPROVED";

        t.explanation = String.join("; ", ruleResult.reasons())
                + "; ML fraud probability " + String.format(Locale.US, "%.0f%%", prob * 100.0);
    }
}
