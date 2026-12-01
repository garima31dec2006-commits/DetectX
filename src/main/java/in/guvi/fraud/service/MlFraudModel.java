package in.guvi.fraud.service;

import in.guvi.fraud.dao.LocationDao;
import in.guvi.fraud.dao.ModelRunDao;
import in.guvi.fraud.model.ModelRun;
import in.guvi.fraud.model.Transaction;
import weka.classifiers.trees.RandomForest;
import weka.core.Attribute;
import weka.core.DenseInstance;
import weka.core.Instances;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Weka RandomForest fraud model trained on synthetic seed data plus analyst-reviewed feedback cases.
 * Demonstration supervised model: synthetic seed data is not production evidence.
 */
public class MlFraudModel {
    private static final String SEED_RESOURCE = "/training-transactions.csv";

    private RandomForest model;
    private Instances header;
    private int seedRows;
    private int feedbackRows;
    private ModelRun latestRun;

    /** Convenience startup/default training without feedback rows or persistence. */
    public synchronized void train() throws Exception {
        train(List.of(), null, "system", null);
    }

    /** Trains on seed CSV + reviewed transactions, runs 10-fold CV, and optionally persists metrics. */
    public synchronized ModelRun train(List<Transaction> feedbackCases, LocationDao locationDao,
                                       String actor, ModelRunDao modelRunDao) throws Exception {
        Instances dataset = buildEmptySchema();
        int loadedSeed = loadSeedRows(dataset);
        int loadedFeedback = appendFeedbackRows(dataset, feedbackCases, locationDao);

        RandomForest rf = new RandomForest();
        rf.setNumIterations(100);
        rf.setMaxDepth(10);
        rf.setSeed(42);

        ModelEvaluator evaluator = new ModelEvaluator();
        ModelRun metrics = evaluator.evaluate(rf, dataset, actor, loadedSeed, loadedFeedback);

        // Fit final model on full dataset after cross-validation
        rf.buildClassifier(dataset);

        this.model = rf;
        this.header = new Instances(dataset, 0);
        this.seedRows = loadedSeed;
        this.feedbackRows = loadedFeedback;

        if (modelRunDao != null) {
            this.latestRun = modelRunDao.save(metrics);
        } else {
            this.latestRun = metrics;
        }
        return this.latestRun;
    }

    public synchronized double probability(double amount, int highRisk, int unverified,
                                          int recentCount, double amountRatio, int night, int newLocation) throws Exception {
        if (model == null) {
            train();
        }
        DenseInstance x = new DenseInstance(header.numAttributes());
        x.setDataset(header);
        x.setValue(0, amount);
        x.setValue(1, highRisk);
        x.setValue(2, unverified);
        x.setValue(3, recentCount);
        x.setValue(4, amountRatio);
        x.setValue(5, night);
        x.setValue(6, newLocation);
        x.setMissing(7);

        double[] dist = model.distributionForInstance(x);
        int fraudIdx = header.classAttribute().indexOfValue("1");
        return dist[fraudIdx < 0 ? dist.length - 1 : fraudIdx];
    }

    public synchronized int rows() {
        return seedRows + feedbackRows;
    }

    public synchronized int seedRows() {
        return seedRows;
    }

    public synchronized int feedbackRows() {
        return feedbackRows;
    }

    public synchronized ModelRun latestRun() {
        return latestRun;
    }

    private Instances buildEmptySchema() {
        ArrayList<Attribute> attrs = new ArrayList<>();
        attrs.add(new Attribute("amount"));
        attrs.add(new Attribute("highRiskLocation"));
        attrs.add(new Attribute("unverifiedPayment"));
        attrs.add(new Attribute("recentCount"));
        attrs.add(new Attribute("amountRatio"));
        attrs.add(new Attribute("night"));
        attrs.add(new Attribute("newLocation"));
        attrs.add(new Attribute("fraud", List.of("0", "1")));
        Instances ds = new Instances("DetectXFraud", attrs, 700);
        ds.setClassIndex(ds.numAttributes() - 1);
        return ds;
    }

    private int loadSeedRows(Instances dataset) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(SEED_RESOURCE)) {
            if (in == null) {
                throw new FileNotFoundException(SEED_RESOURCE);
            }
            int count = 0;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line = br.readLine(); // skip header
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty()) continue;
                    String[] p = line.split(",");
                    if (p.length < 8) continue;
                    DenseInstance row = new DenseInstance(dataset.numAttributes());
                    row.setDataset(dataset);
                    row.setValue(0, Double.parseDouble(p[0].trim()));
                    row.setValue(1, Integer.parseInt(p[1].trim()));
                    row.setValue(2, Integer.parseInt(p[2].trim()));
                    row.setValue(3, Integer.parseInt(p[3].trim()));
                    row.setValue(4, Double.parseDouble(p[4].trim()));
                    row.setValue(5, Integer.parseInt(p[5].trim()));
                    row.setValue(6, Integer.parseInt(p[6].trim()));
                    row.setValue(7, p[7].trim().equals("1") ? "1" : "0");
                    dataset.add(row);
                    count++;
                }
            }
            return count;
        }
    }

    private int appendFeedbackRows(Instances dataset, List<Transaction> feedbackCases, LocationDao locationDao) throws Exception {
        if (feedbackCases == null || feedbackCases.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Transaction t : feedbackCases) {
            if (!"FRAUD".equals(t.reviewOutcome) && !"LEGITIMATE".equals(t.reviewOutcome)) {
                continue;
            }
            boolean hr = (locationDao != null && locationDao.isHighRisk(t.location))
                    || (t.location != null && (t.location.toLowerCase(Locale.ROOT).contains("high-risk")
                    || t.location.toLowerCase(Locale.ROOT).contains("unknown")));
            String pm = t.paymentMethod == null ? "" : t.paymentMethod.toLowerCase(Locale.ROOT);
            boolean unv = pm.contains("unverified") || pm.contains("gift");

            DenseInstance row = new DenseInstance(dataset.numAttributes());
            row.setDataset(dataset);
            row.setValue(0, t.amount == null ? 0.0 : t.amount.doubleValue());
            row.setValue(1, hr ? 1 : 0);
            row.setValue(2, unv ? 1 : 0);
            row.setValue(3, t.recentCount);
            row.setValue(4, t.amountRatio > 0 ? t.amountRatio : 1.0);
            row.setValue(5, t.night ? 1 : 0);
            row.setValue(6, t.newLocation ? 1 : 0);
            row.setValue(7, "FRAUD".equals(t.reviewOutcome) ? "1" : "0");
            dataset.add(row);
            count++;
        }
        return count;
    }
}
