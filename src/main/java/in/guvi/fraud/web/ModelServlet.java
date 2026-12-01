package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.dao.LocationDao;
import in.guvi.fraud.dao.ModelRunDao;
import in.guvi.fraud.dao.TransactionDao;
import in.guvi.fraud.model.ModelRun;
import in.guvi.fraud.service.MlFraudModel;
import in.guvi.fraud.util.Flash;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Displays ML model cross-validation metrics, confusion matrix, run history, and triggers retraining.
 */
@WebServlet("/admin/model")
public class ModelServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Flash.consume(req);
        MlFraudModel model = (MlFraudModel) getServletContext().getAttribute("model");
        ModelRunDao modelRunDao = (ModelRunDao) getServletContext().getAttribute("modelRunDao");
        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");

        try {
            req.setAttribute("latestRun", model.latestRun() != null ? model.latestRun() : modelRunDao.latest());
            req.setAttribute("runs", modelRunDao.listRecent(10));
            req.setAttribute("availableFeedback", txDao.listReviewedLabeled().size());
            req.getRequestDispatcher("/WEB-INF/views/model.jsp").forward(req, res);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        HttpSession session = req.getSession(false);
        String actor = (String) session.getAttribute("username");

        MlFraudModel model = (MlFraudModel) getServletContext().getAttribute("model");
        ModelRunDao modelRunDao = (ModelRunDao) getServletContext().getAttribute("modelRunDao");
        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        LocationDao locationDao = (LocationDao) getServletContext().getAttribute("locationDao");
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");

        try {
            var feedback = txDao.listReviewedLabeled();
            ModelRun run = model.train(feedback, locationDao, actor, modelRunDao);
            auditDao.log(actor, "MODEL_RETRAINED",
                    "Seed=" + run.seedRows + ", Feedback=" + run.feedbackRows + ", Acc=" + run.accuracy + "%, F1=" + run.fraudF1 + "%");
            Flash.success(req, "Model retrained on " + run.getTotalRows() + " rows (10-fold CV Accuracy: "
                    + run.accuracy + "%, Fraud F1: " + run.fraudF1 + "%).");
            res.sendRedirect(req.getContextPath() + "/admin/model");
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
