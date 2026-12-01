package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.dao.UserDao;
import in.guvi.fraud.model.User;
import in.guvi.fraud.service.PasswordHasher;
import in.guvi.fraud.util.Flash;
import in.guvi.fraud.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Self-service registration for standard customer accounts (always assigned role='user').
 */
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Flash.consume(req);
        req.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(req, res);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        String usernameRaw = Validator.clean(req.getParameter("username"));
        String fullNameRaw = Validator.clean(req.getParameter("fullName"));
        String password = req.getParameter("password");
        String confirm = req.getParameter("confirmPassword");

        UserDao userDao = (UserDao) getServletContext().getAttribute("userDao");
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");

        try {
            String username = Validator.validateUsername(usernameRaw);
            String fullName = Validator.validateFullName(fullNameRaw);
            Validator.validatePassword(password);
            if (!password.equals(confirm)) {
                throw new IllegalArgumentException("Passwords do not match.");
            }
            if (userDao.findByUsername(username) != null) {
                throw new IllegalArgumentException("That username is already taken.");
            }

            String customerId = userDao.nextCustomerId();
            User created = userDao.createUser(username, fullName, PasswordHasher.hash(password), "user", customerId);
            auditDao.log(created.username, "USER_REGISTERED", "Customer ID " + created.customerId);

            Flash.success(req, "Account created for " + created.username + " (" + created.customerId + "). Sign in below.");
            res.sendRedirect(req.getContextPath() + "/login");
        } catch (IllegalArgumentException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("usernameVal", usernameRaw);
            req.setAttribute("fullNameVal", fullNameRaw);
            req.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(req, res);
        } catch (Exception e) {
            throw new ServletException("Registration failed", e);
        }
    }
}
