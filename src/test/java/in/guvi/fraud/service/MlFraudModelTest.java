package in.guvi.fraud.service;

import in.guvi.fraud.model.ModelRun;
import in.guvi.fraud.model.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MlFraudModelTest {

    @Test
    void trainsOnExpandedDatasetAndEvaluatesCrossValidation() throws Exception {
        MlFraudModel model = new MlFraudModel();
        model.train();

        assertEquals(600, model.rows());
        ModelRun run = model.latestRun();
        assertNotNull(run);
        assertTrue(run.accuracy > 80.0, "Expected CV accuracy > 80%, got " + run.accuracy);
        assertTrue(run.fraudF1 > 75.0, "Expected Fraud F1 > 75%, got " + run.fraudF1);
        assertTrue(run.auc > 0.85, "Expected ROC AUC > 0.85, got " + run.auc);

        double cleanProb = model.probability(600, 0, 0, 0, 1.0, 0, 0);
        double riskyProb = model.probability(85000, 1, 1, 5, 6.0, 1, 1);
        assertTrue(riskyProb > cleanProb, "High-risk profile must score higher than clean profile");
        assertTrue(riskyProb >= 0.70, "Expected high fraud probability, got " + riskyProb);
        assertTrue(cleanProb <= 0.30, "Expected low fraud probability, got " + cleanProb);
    }

    @Test
    void retrainingIncludesReviewedFeedbackRows() throws Exception {
        Transaction fb = new Transaction();
        fb.amount = new BigDecimal("42000");
        fb.location = "Unknown / VPN";
        fb.paymentMethod = "Gift Card";
        fb.recentCount = 4;
        fb.amountRatio = 4.5;
        fb.night = true;
        fb.newLocation = true;
        fb.reviewOutcome = "FRAUD";

        MlFraudModel model = new MlFraudModel();
        ModelRun run = model.train(List.of(fb), null, "tester", null);
        assertEquals(600, run.seedRows);
        assertEquals(1, run.feedbackRows);
        assertEquals(601, model.rows());
    }
}
