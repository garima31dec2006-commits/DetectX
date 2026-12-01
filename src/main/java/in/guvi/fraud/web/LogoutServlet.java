package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.util.Flash;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Terminates the authenticated session via POST + CSRF only.
 */
@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        res.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "Logout must be submitted as POST.");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            String actor = (String) session.getAttribute("username");
            AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");
            if (auditDao != null && actor != null) {
                auditDao.log(actor, "LOGOUT", "User signed out");
            }
            session.invalidate();
        }
        Flash.success(req, "You have been signed out.");
        res.sendRedirect(req.getContextPath() + "/login");
    }
}
