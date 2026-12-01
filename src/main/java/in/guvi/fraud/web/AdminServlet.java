package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.dao.SettingsDao;
import in.guvi.fraud.dao.TransactionDao;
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
        MlFraudModel model = (MlFraudModel) getServletContext().getAttribute("model");

        try {
            req.setAttribute("tx", txDao.listFlagged(200));
            req.setAttribute("total", txDao.countAll());
            req.setAttribute("flagged", txDao.countFlagged());
            req.setAttribute("reviewed", txDao.countReviewed());
            req.setAttribute("check", settingsDao.getInt("check", 30));
            req.setAttribute("review", settingsDao.getInt("review", 60));
            req.setAttribute("rows", model.rows());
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
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");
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
                case "review" -> {
                    long id = Validator.parsePositiveId(req.getParameter("id"), "transaction id");
                    String outcome = Validator.validateReviewOutcome(req.getParameter("outcome"));
                    String note = Validator.cleanNote(req.getParameter("note"));
                    txDao.review(id, outcome, note, actor);
                    auditDao.log(actor, "CASE_REVIEWED", "Tx #" + id + " marked " + outcome);
                    Flash.success(req, "Transaction #" + id + " marked as " + outcome + ".");
                }
                case "retrain" -> {
                    model.train();
                    auditDao.log(actor, "MODEL_RETRAINED", "Seed rows: " + model.rows());
                    Flash.success(req, "Model retrained successfully (" + model.rows() + " rows).");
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
