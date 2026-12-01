package in.guvi.fraud.util;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Centralized server-side input validation and sanitization.
 */
public final class Validator {
    public static final BigDecimal MIN_AMOUNT = new BigDecimal("0.01");
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("10000000.00");
    public static final List<String> PAYMENT_METHODS = List.of(
            "UPI",
            "Credit Card",
            "Debit Card",
            "Net Banking",
            "Unverified Wallet",
            "Gift Card"
    );
    private static final Set<String> PAYMENT_SET = Set.copyOf(PAYMENT_METHODS);
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,40}$");

    private Validator() {}

    public static String clean(String raw) {
        return raw == null ? "" : raw.trim();
    }

    public static BigDecimal parseAmount(String raw) {
        String s = clean(raw);
        if (s.isEmpty()) {
            throw new IllegalArgumentException("Amount is required.");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid numeric amount (for example, 1250.00).");
        }
        if (value.scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most two decimal places.");
        }
        if (value.compareTo(MIN_AMOUNT) < 0 || value.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Amount must be between ₹0.01 and ₹1,00,00,000.00.");
        }
        return value;
    }

    public static String validatePaymentMethod(String raw) {
        String s = clean(raw);
        if (!PAYMENT_SET.contains(s)) {
            throw new IllegalArgumentException("Select a valid payment method from the list.");
        }
        return s;
    }

    public static String validateLocationName(String raw) {
        String s = clean(raw);
        if (s.isEmpty() || s.length() > 100) {
            throw new IllegalArgumentException("Select a valid location (up to 100 characters).");
        }
        return s;
    }

    public static String validateUsername(String raw) {
        String s = clean(raw);
        if (!USERNAME_PATTERN.matcher(s).matches()) {
            throw new IllegalArgumentException("Username must be 3–40 characters using letters, numbers, dots, underscores, or hyphens.");
        }
        return s;
    }

    public static String validateFullName(String raw) {
        String s = clean(raw);
        if (s.length() < 2 || s.length() > 80) {
            throw new IllegalArgumentException("Full name must be between 2 and 80 characters.");
        }
        return s;
    }

    public static String validatePassword(String raw) {
        if (raw == null || raw.length() < 6 || raw.length() > 100) {
            throw new IllegalArgumentException("Password must be between 6 and 100 characters.");
        }
        return raw;
    }

    public static int parseIntInRange(String raw, String label, int min, int max) {
        String s = clean(raw);
        if (s.isEmpty()) {
            throw new IllegalArgumentException(label + " is required.");
        }
        try {
            int v = Integer.parseInt(s);
            if (v < min || v > max) {
                throw new IllegalArgumentException(label + " must be between " + min + " and " + max + ".");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(label + " must be a whole number.");
        }
    }

    public static long parsePositiveId(String raw, String label) {
        String s = clean(raw);
        try {
            long id = Long.parseLong(s);
            if (id <= 0) {
                throw new IllegalArgumentException("Invalid " + label + ".");
            }
            return id;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + label + ".");
        }
    }

    public static void validateThresholds(int check, int review) {
        if (check < 1 || review > 100 || review <= check) {
            throw new IllegalArgumentException("Thresholds must satisfy 1 <= CHECK < REVIEW <= 100.");
        }
    }

    public static String validateReviewOutcome(String raw) {
        String s = clean(raw).toUpperCase();
        if (!"FRAUD".equals(s) && !"LEGITIMATE".equals(s)) {
            throw new IllegalArgumentException("Select a review outcome: FRAUD or LEGITIMATE.");
        }
        return s;
    }

    public static String cleanNote(String raw) {
        String s = clean(raw);
        if (s.isEmpty()) {
            return "Reviewed by analyst";
        }
        return s.length() > 500 ? s.substring(0, 500) : s;
    }

    public static String validateRiskTier(String raw) {
        String s = clean(raw).toUpperCase();
        if (!"NORMAL".equals(s) && !"HIGH".equals(s)) {
            throw new IllegalArgumentException("Risk tier must be NORMAL or HIGH.");
        }
        return s;
    }
}
