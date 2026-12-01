package in.guvi.fraud.web;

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
 * Displays the detailed risk assessment for a single transaction owned by the signed-in user.
 */
@WebServlet("/user/result")
public class ResultServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Flash.consume(req);
        HttpSession session = req.getSession(false);
        long userId = (Long) session.getAttribute("userId");
        String customerId = (String) session.getAttribute("customerId");

        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        SettingsDao settingsDao = (SettingsDao) getServletContext().getAttribute("settingsDao");

        try {
            long id = Validator.parsePositiveId(req.getParameter("id"), "transaction id");
            Transaction tx = txDao.findByIdForOwner(id, userId, customerId);
            if (tx == null) {
                res.sendError(HttpServletResponse.SC_NOT_FOUND, "Transaction not found or belongs to another account.");
                return;
            }
            req.setAttribute("tx", tx);
            req.setAttribute("reasons", tx.explanation == null ? new String[0] : Arrays.stream(tx.explanation.split(";"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList());
            req.setAttribute("check", settingsDao.getInt("check", 30));
            req.setAttribute("review", settingsDao.getInt("review", 60));
            req.getRequestDispatcher("/WEB-INF/views/result.jsp").forward(req, res);
        } catch (IllegalArgumentException e) {
            res.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
