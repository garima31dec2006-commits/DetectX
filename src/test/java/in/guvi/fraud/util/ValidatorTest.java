package in.guvi.fraud.util;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorTest {

    @Test
    void parseAmountAcceptsValidAndRejectsOutOfRangeOrMalformed() {
        assertEquals(new BigDecimal("1250.50"), Validator.parseAmount(" 1250.50 "));
        assertThrows(IllegalArgumentException.class, () -> Validator.parseAmount("0"));
        assertThrows(IllegalArgumentException.class, () -> Validator.parseAmount("-10"));
        assertThrows(IllegalArgumentException.class, () -> Validator.parseAmount("10000000.01"));
        assertThrows(IllegalArgumentException.class, () -> Validator.parseAmount("12.345"));
        assertThrows(IllegalArgumentException.class, () -> Validator.parseAmount("abc"));
    }

    @Test
    void paymentMethodWhitelistEnforced() {
        assertEquals("UPI", Validator.validatePaymentMethod("UPI"));
        assertEquals("Gift Card", Validator.validatePaymentMethod("Gift Card"));
        assertThrows(IllegalArgumentException.class, () -> Validator.validatePaymentMethod("Crypto"));
    }

    @Test
    void thresholdsAndOutcomeValidation() {
        assertDoesNotThrow(() -> Validator.validateThresholds(30, 60));
        assertThrows(IllegalArgumentException.class, () -> Validator.validateThresholds(60, 60));
        assertThrows(IllegalArgumentException.class, () -> Validator.validateThresholds(0, 60));
        assertThrows(IllegalArgumentException.class, () -> Validator.validateThresholds(30, 101));

        assertEquals("FRAUD", Validator.validateReviewOutcome("fraud"));
        assertEquals("LEGITIMATE", Validator.validateReviewOutcome("LEGITIMATE"));
        assertThrows(IllegalArgumentException.class, () -> Validator.validateReviewOutcome("MAYBE"));
    }

    @Test
    void csvCellNeutralizesFormulaInjection() {
        assertEquals("\"'=CMD('calc')\"", CsvUtil.cell("=CMD('calc')"));
        assertEquals("\"'+1+1\"", CsvUtil.cell("+1+1"));
        assertEquals("\"'-2\"", CsvUtil.cell("-2"));
        assertEquals("\"'@SUM(A1)\"", CsvUtil.cell("@SUM(A1)"));
        assertEquals("\"hello, \"\"world\"\"\"", CsvUtil.cell("hello, \"world\""));
    }
}
