package in.guvi.fraud.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic, explainable fraud rules with calibrated score floors aligned with CHECK/REVIEW thresholds.
 */
public class RuleEngine {
    public static final BigDecimal VERY_LARGE_AMOUNT = new BigDecimal("50000");
    public static final BigDecimal ELEVATED_AMOUNT = new BigDecimal("20000");

    public record RuleResult(int ruleScore, List<String> reasons) {}

    public RuleResult evaluate(BigDecimal amount, boolean highRiskLocation, boolean unverifiedPayment,
                               int recentCount, double amountRatio, boolean night, boolean newLocation) {
        int floor = 0;
        int triggeredRules = 0;
        List<String> reasons = new ArrayList<>();

        if (amount.compareTo(VERY_LARGE_AMOUNT) >= 0) {
            floor = Math.max(floor, 45);
            triggeredRules++;
            reasons.add("Very large amount (>= ₹50,000)");
        } else if (amount.compareTo(ELEVATED_AMOUNT) >= 0) {
            floor = Math.max(floor, 30);
            triggeredRules++;
            reasons.add("Elevated amount (>= ₹20,000)");
        }

        if (highRiskLocation) {
            floor = Math.max(floor, 35);
            triggeredRules++;
            reasons.add("High-risk or VPN/unknown location");
        }

        if (unverifiedPayment) {
            floor = Math.max(floor, 30);
            triggeredRules++;
            reasons.add("Payment method requires verification");
        }

        if (recentCount >= 3) {
            floor = Math.max(floor, 35);
            triggeredRules++;
            reasons.add("High velocity (" + recentCount + " transactions in past hour)");
        }

        if (amountRatio >= 4.0) {
            floor = Math.max(floor, 30);
            triggeredRules++;
            reasons.add(String.format(java.util.Locale.US, "Amount is %.1fx customer average", amountRatio));
        }

        if (night && newLocation) {
            floor = Math.max(floor, 30);
            triggeredRules++;
            reasons.add("Late-night transaction from a new location");
        }

        // Compound risk escalation when multiple independent signals trigger together
        if (triggeredRules >= 2) {
            int compound = Math.min(95, 45 + (triggeredRules * 12));
            floor = Math.max(floor, compound);
        }

        if (reasons.isEmpty()) {
            reasons.add("No configured risk indicators detected");
        }

        return new RuleResult(Math.min(floor, 100), List.copyOf(reasons));
    }
}
