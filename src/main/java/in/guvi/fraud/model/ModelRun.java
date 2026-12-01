package in.guvi.fraud.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ModelRun {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public long id;
    public LocalDateTime trainedAt;
    public String trainedBy;
    public int seedRows;
    public int feedbackRows;
    public double accuracy;
    public double fraudPrecision;
    public double fraudRecall;
    public double fraudF1;
    public double auc;
    public int tp;
    public int fp;
    public int tn;
    public int fn;

    public long getId() { return id; }
    public LocalDateTime getTrainedAt() { return trainedAt; }
    public String getFormattedTrainedAt() { return trainedAt == null ? "" : trainedAt.format(DISPLAY_FMT); }
    public String getTrainedBy() { return trainedBy; }
    public int getSeedRows() { return seedRows; }
    public int getFeedbackRows() { return feedbackRows; }
    public int getTotalRows() { return seedRows + feedbackRows; }
    public double getAccuracy() { return accuracy; }
    public double getFraudPrecision() { return fraudPrecision; }
    public double getFraudRecall() { return fraudRecall; }
    public double getFraudF1() { return fraudF1; }
    public double getAuc() { return auc; }
    public int getTp() { return tp; }
    public int getFp() { return fp; }
    public int getTn() { return tn; }
    public int getFn() { return fn; }
}
