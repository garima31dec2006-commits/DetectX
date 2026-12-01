package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.dao.LocationDao;
import in.guvi.fraud.dao.TransactionDao;
import in.guvi.fraud.model.Transaction;
import in.guvi.fraud.service.DetectionService;
import in.guvi.fraud.util.Flash;
import in.guvi.fraud.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

@WebServlet("/user")
public class UserServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Flash.consume(req);
        HttpSession session = req.getSession(false);
        long userId = (Long) session.getAttribute("userId");
        String customerId = (String) session.getAttribute("customerId");

        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        LocationDao locDao = (LocationDao) getServletContext().getAttribute("locationDao");

        try {
            req.setAttribute("tx", txDao.listByUser(userId, customerId, 100));
            req.setAttribute("locations", locDao.listAll());
            req.setAttribute("paymentMethods", Validator.PAYMENT_METHODS);
            req.getRequestDispatcher("/WEB-INF/views/user.jsp").forward(req, res);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        HttpSession session = req.getSession(false);
        long userId = (Long) session.getAttribute("userId");
        String username = (String) session.getAttribute("username");
        String customerId = (String) session.getAttribute("customerId");

        String amountRaw = Validator.clean(req.getParameter("amount"));
        String methodRaw = Validator.clean(req.getParameter("paymentMethod"));
        String locationRaw = Validator.clean(req.getParameter("location"));

        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        LocationDao locDao = (LocationDao) getServletContext().getAttribute("locationDao");
        DetectionService detector = (DetectionService) getServletContext().getAttribute("detector");
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");

        try {
            Transaction t = new Transaction();
            t.userId = userId;
            t.customerId = customerId;
            t.amount = Validator.parseAmount(amountRaw);
            t.paymentMethod = Validator.validatePaymentMethod(methodRaw);
            t.location = Validator.validateLocationName(locationRaw);
            if (locDao.findByName(t.location) == null) {
                throw new IllegalArgumentException("Select a valid location from the list.");
            }

            detector.evaluate(t);
            long savedId = txDao.save(t);
            auditDao.log(username, "TX_SUBMITTED", "Tx #" + savedId + " ₹" + t.amount + " -> " + t.decision + " (" + t.riskScore + ")");

            Flash.success(req, "Transaction #" + savedId + " analyzed: " + t.decision + " (Risk " + t.riskScore + "/100).");
            res.sendRedirect(req.getContextPath() + "/user/result?id=" + savedId);
        } catch (IllegalArgumentException e) {
            Flash.error(req, e.getMessage());
            Flash.put(req, "amountVal", amountRaw);
            Flash.put(req, "paymentMethodVal", methodRaw);
            Flash.put(req, "locationVal", locationRaw);
            res.sendRedirect(req.getContextPath() + "/user");
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
