package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.dao.SettingsDao;
import in.guvi.fraud.dao.TransactionDao;
import in.guvi.fraud.model.Transaction;
import in.guvi.fraud.util.Flash;
import in.guvi.fraud.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Arrays;

/**
 * Single case inspection and analyst review workflow with prev/next case navigation.
 */
@WebServlet("/admin/case")
public class CaseServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Flash.consume(req);
        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        SettingsDao settingsDao = (SettingsDao) getServletContext().getAttribute("settingsDao");

        try {
            long id = Validator.parsePositiveId(req.getParameter("id"), "case id");
            Transaction tx = txDao.findById(id);
            if (tx == null) {
                res.sendError(HttpServletResponse.SC_NOT_FOUND, "Transaction #" + id + " was not found.");
                return;
            }
            long[] adj = txDao.findAdjacentIds(id);
            req.setAttribute("tx", tx);
            req.setAttribute("newerId", adj[0]);
            req.setAttribute("olderId", adj[1]);
            req.setAttribute("reasons", tx.explanation == null ? new String[0] : Arrays.stream(tx.explanation.split(";"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList());
            req.setAttribute("check", settingsDao.getInt("check", 30));
            req.setAttribute("review", settingsDao.getInt("review", 60));
            req.getRequestDispatcher("/WEB-INF/views/case.jsp").forward(req, res);
        } catch (IllegalArgumentException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        HttpSession session = req.getSession(false);
        String actor = (String) session.getAttribute("username");

        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");

        long id = 0;
        try {
            id = Validator.parsePositiveId(req.getParameter("id"), "case id");
            if (txDao.findById(id) == null) {
                res.sendError(HttpServletResponse.SC_NOT_FOUND, "Transaction #" + id + " was not found.");
                return;
            }
            String outcome = Validator.validateReviewOutcome(req.getParameter("outcome"));
            String note = Validator.cleanNote(req.getParameter("note"));
            txDao.review(id, outcome, note, actor);
            auditDao.log(actor, "CASE_REVIEWED", "Case #" + id + " marked " + outcome);
            Flash.success(req, "Case #" + id + " marked as " + outcome + ".");
            res.sendRedirect(req.getContextPath() + "/admin/case?id=" + id);
        } catch (IllegalArgumentException e) {
            Flash.error(req, e.getMessage());
            res.sendRedirect(req.getContextPath() + (id > 0 ? "/admin/case?id=" + id : "/admin/cases"));
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
