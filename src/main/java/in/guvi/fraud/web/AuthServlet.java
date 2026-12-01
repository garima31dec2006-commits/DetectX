package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.dao.UserDao;
import in.guvi.fraud.model.User;
import in.guvi.fraud.service.PasswordHasher;
import in.guvi.fraud.util.Csrf;
import in.guvi.fraud.util.Flash;
import in.guvi.fraud.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;

/**
 * Handles user sign-in against PBKDF2-hashed database accounts with session fixation protection.
 */
@WebServlet("/login")
public class AuthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        HttpSession existing = req.getSession(false);
        if (existing != null && existing.getAttribute("userId") != null) {
            String role = (String) existing.getAttribute("role");
            res.sendRedirect(req.getContextPath() + ("admin".equals(role) ? "/admin" : "/user"));
            return;
        }
        Flash.consume(req);
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        String username = Validator.clean(req.getParameter("username"));
        String password = req.getParameter("password");

        UserDao userDao = (UserDao) getServletContext().getAttribute("userDao");
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");

        try {
            User user = username.isEmpty() ? null : userDao.findByUsername(username);
            if (user == null || !PasswordHasher.verify(password, user.passwordHash)) {
                auditDao.log(username.isEmpty() ? "anonymous" : username, "LOGIN_FAILED", "Invalid username or password");
                req.setAttribute("error", "Invalid username or password.");
                req.setAttribute("usernameVal", username);
                req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, res);
                return;
            }

            // Regenerate session ID to prevent session fixation
            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession session = req.getSession(true);
            session.setMaxInactiveInterval(1800);
            session.setAttribute("userId", user.id);
            session.setAttribute("username", user.username);
            session.setAttribute("fullName", user.fullName);
            session.setAttribute("role", user.role);
            session.setAttribute("customerId", user.customerId);
            Csrf.token(session);

            auditDao.log(user.username, "LOGIN_SUCCESS", "Role: " + user.role);
            res.sendRedirect(req.getContextPath() + ("admin".equals(user.role) ? "/admin" : "/user"));
        } catch (SQLException e) {
            throw new ServletException("Authentication lookup failed", e);
        }
    }
}
