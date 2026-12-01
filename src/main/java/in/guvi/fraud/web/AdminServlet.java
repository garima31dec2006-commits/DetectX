package in.guvi.fraud.web;

import in.guvi.fraud.dao.*;
import in.guvi.fraud.service.MlFraudModel;
import in.guvi.fraud.util.Flash;
import in.guvi.fraud.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/admin")
public class AdminServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Flash.consume(req);
        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        SettingsDao settingsDao = (SettingsDao) getServletContext().getAttribute("settingsDao");
        LocationDao locationDao = (LocationDao) getServletContext().getAttribute("locationDao");
        MlFraudModel model = (MlFraudModel) getServletContext().getAttribute("model");

        try {
            req.setAttribute("tx", txDao.listFlagged(15));
            req.setAttribute("total", txDao.countAll());
            req.setAttribute("flagged", txDao.countFlagged());
            req.setAttribute("pendingFlagged", txDao.countUnreviewedFlagged());
            req.setAttribute("reviewed", txDao.countReviewed());
            req.setAttribute("check", settingsDao.getInt("check", 30));
            req.setAttribute("review", settingsDao.getInt("review", 60));
            req.setAttribute("rows", model.rows());
            req.setAttribute("latestRun", model.latestRun());
            req.setAttribute("locations", locationDao.listAll());
            req.getRequestDispatcher("/WEB-INF/views/admin.jsp").forward(req, res);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        HttpSession session = req.getSession(false);
        String actor = (String) session.getAttribute("username");

        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        SettingsDao settingsDao = (SettingsDao) getServletContext().getAttribute("settingsDao");
        LocationDao locationDao = (LocationDao) getServletContext().getAttribute("locationDao");
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");
        ModelRunDao modelRunDao = (ModelRunDao) getServletContext().getAttribute("modelRunDao");
        MlFraudModel model = (MlFraudModel) getServletContext().getAttribute("model");

        String action = Validator.clean(req.getParameter("action"));
        try {
            switch (action) {
                case "settings" -> {
                    int check = Validator.parseIntInRange(req.getParameter("check"), "CHECK threshold", 1, 99);
                    int review = Validator.parseIntInRange(req.getParameter("review"), "REVIEW threshold", 2, 100);
                    Validator.validateThresholds(check, review);
                    settingsDao.setInt("check", check);
                    settingsDao.setInt("review", review);
                    auditDao.log(actor, "THRESHOLDS_UPDATED", "CHECK=" + check + ", REVIEW=" + review);
                    Flash.success(req, "Detection thresholds updated (CHECK=" + check + ", REVIEW=" + review + ").");
                }
                case "location_upsert" -> {
                    String locName = Validator.validateLocationName(req.getParameter("locationName"));
                    String tier = Validator.validateRiskTier(req.getParameter("riskTier"));
                    locationDao.upsert(locName, tier);
                    auditDao.log(actor, "LOCATION_UPDATED", locName + " -> " + tier);
                    Flash.success(req, "Location '" + locName + "' saved as " + tier + ".");
                }
                case "location_delete" -> {
                    String locName = Validator.validateLocationName(req.getParameter("locationName"));
                    if (locationDao.count() <= 1) {
                        throw new IllegalArgumentException("At least one location must remain configured.");
                    }
                    locationDao.delete(locName);
                    auditDao.log(actor, "LOCATION_DELETED", locName);
                    Flash.success(req, "Location '" + locName + "' removed.");
                }
                case "review" -> {
                    long id = Validator.parsePositiveId(req.getParameter("id"), "transaction id");
                    String outcome = Validator.validateReviewOutcome(req.getParameter("outcome"));
                    String note = Validator.cleanNote(req.getParameter("note"));
                    txDao.review(id, outcome, note, actor);
                    auditDao.log(actor, "CASE_REVIEWED", "Tx #" + id + " marked " + outcome);
                    Flash.success(req, "Transaction #" + id + " marked as " + outcome + ".");
                }
                case "retrain" -> {
                    var run = model.train(txDao.listReviewedLabeled(), locationDao, actor, modelRunDao);
                    auditDao.log(actor, "MODEL_RETRAINED",
                            "Rows=" + run.getTotalRows() + ", Acc=" + run.accuracy + "%, F1=" + run.fraudF1 + "%");
                    Flash.success(req, "Model retrained: Accuracy " + run.accuracy + "%, Fraud F1 " + run.fraudF1 + "%.");
                }
                default -> throw new IllegalArgumentException("Unknown admin action.");
            }
        } catch (IllegalArgumentException e) {
            Flash.error(req, e.getMessage());
        } catch (Exception e) {
            throw new ServletException(e);
        }

        res.sendRedirect(req.getContextPath() + "/admin");
    }
}
