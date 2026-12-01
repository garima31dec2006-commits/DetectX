package in.guvi.fraud.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class RuleEngineTest {
    private final RuleEngine engine = new RuleEngine();

    @Test
    void cleanTransactionProducesZeroFloor() {
        var res = engine.evaluate(new BigDecimal("500"), false, false, 0, 1.0, false, false);
        assertEquals(0, res.ruleScore());
        assertEquals(1, res.reasons().size());
        assertTrue(res.reasons().get(0).contains("No configured risk indicators"));
    }

    @Test
    void singleSignalsMeetCheckThresholdWithoutContradiction() {
        var unverified = engine.evaluate(new BigDecimal("500"), false, true, 0, 1.0, false, false);
        assertTrue(unverified.ruleScore() >= 30, "Unverified payment must reach default CHECK=30");

        var elevated = engine.evaluate(new BigDecimal("25000"), false, false, 0, 1.0, false, false);
        assertTrue(elevated.ruleScore() >= 30, "Elevated amount must reach default CHECK=30");

        var highRiskLoc = engine.evaluate(new BigDecimal("500"), true, false, 0, 1.0, false, false);
        assertTrue(highRiskLoc.ruleScore() >= 35);
    }

    @Test
    void compoundRiskEscalatesScore() {
        var res = engine.evaluate(new BigDecimal("75000"), true, true, 4, 5.0, true, true);
        assertTrue(res.ruleScore() >= 80);
        assertTrue(res.reasons().size() >= 5);
    }
}
