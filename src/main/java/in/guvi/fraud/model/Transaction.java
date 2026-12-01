package in.guvi.fraud.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Transaction {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public long id;
    public Long userId;
    public String customerId;
    public BigDecimal amount;
    public String paymentMethod;
    public String location;
    public LocalDateTime createdAt;
    public int riskScore;
    public String decision;
    public String explanation;
    public int recentCount;
    public double mlProbability;
    public double amountRatio;
    public boolean night;
    public boolean newLocation;
    public boolean reviewed;
    public String reviewNote;
    public String reviewOutcome;
    public String reviewedBy;
    public LocalDateTime reviewedAt;

    public long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getCustomerId() { return customerId; }
    public BigDecimal getAmount() { return amount; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getLocation() { return location; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getFormattedCreatedAt() { return createdAt == null ? "" : createdAt.format(DISPLAY_FMT); }
    public int getRiskScore() { return riskScore; }
    public String getDecision() { return decision; }
    public String getExplanation() { return explanation; }
    public int getRecentCount() { return recentCount; }
    public double getMlProbability() { return mlProbability; }
    public long getMlPercent() { return Math.round(mlProbability * 100.0); }
    public double getAmountRatio() { return amountRatio; }
    public boolean isNight() { return night; }
    public boolean isNewLocation() { return newLocation; }
    public boolean isReviewed() { return reviewed; }
    public String getReviewNote() { return reviewNote; }
    public String getReviewOutcome() { return reviewOutcome; }
    public String getReviewedBy() { return reviewedBy; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public String getFormattedReviewedAt() { return reviewedAt == null ? "" : reviewedAt.format(DISPLAY_FMT); }
}
