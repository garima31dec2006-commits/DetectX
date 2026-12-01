package in.guvi.fraud.service;

import in.guvi.fraud.model.ModelRun;
import weka.classifiers.Classifier;
import weka.classifiers.Evaluation;
import weka.core.Instances;

import java.util.Random;

/**
 * Computes 10-fold cross-validation metrics and confusion matrix counts for a Weka classifier.
 */
public class ModelEvaluator {

    public ModelRun evaluate(Classifier classifier, Instances dataset, String actor, int seedRows, int feedbackRows) throws Exception {
        Evaluation eval = new Evaluation(dataset);
        int folds = Math.min(10, dataset.numInstances());
        eval.crossValidateModel(classifier, dataset, folds, new Random(42));

        int fraudIdx = dataset.classAttribute().indexOfValue("1");
        if (fraudIdx < 0) {
            fraudIdx = 1;
        }
        int legitIdx = fraudIdx == 1 ? 0 : 1;

        double[][] cm = eval.confusionMatrix();
        int tn = (int) Math.round(cm[legitIdx][legitIdx]);
        int fp = (int) Math.round(cm[legitIdx][fraudIdx]);
        int fn = (int) Math.round(cm[fraudIdx][legitIdx]);
        int tp = (int) Math.round(cm[fraudIdx][fraudIdx]);

        ModelRun run = new ModelRun();
        run.trainedBy = actor;
        run.seedRows = seedRows;
        run.feedbackRows = feedbackRows;
        run.accuracy = round2(safeMetric(eval.pctCorrect()));
        run.fraudPrecision = round2(safeMetric(eval.precision(fraudIdx) * 100.0));
        run.fraudRecall = round2(safeMetric(eval.recall(fraudIdx) * 100.0));
        run.fraudF1 = round2(safeMetric(eval.fMeasure(fraudIdx) * 100.0));
        run.auc = round3(safeMetric(eval.areaUnderROC(fraudIdx)));
        run.tp = tp;
        run.fp = fp;
        run.tn = tn;
        run.fn = fn;
        return run;
    }

    private double safeMetric(double v) {
        return Double.isNaN(v) || Double.isInfinite(v) ? 0.0 : v;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
