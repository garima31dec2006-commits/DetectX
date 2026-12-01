package in.guvi.fraud.web.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Enforces authentication and role-based authorization on all protected routes.
 */
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String ctx = req.getContextPath();
        String path = req.getRequestURI().substring(ctx.length());

        if (isPublicPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        String role = session == null ? null : (String) session.getAttribute("role");
        Object userId = session == null ? null : session.getAttribute("userId");

        if (path.isEmpty() || "/".equals(path)) {
            if (userId != null && "admin".equals(role)) {
                res.sendRedirect(ctx + "/admin");
            } else if (userId != null && "user".equals(role)) {
                res.sendRedirect(ctx + "/user");
            } else {
                res.sendRedirect(ctx + "/login");
            }
            return;
        }

        if (userId == null || role == null) {
            res.sendRedirect(ctx + "/login");
            return;
        }

        if ((path.equals("/user") || path.startsWith("/user/")) && !"user".equals(role)) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "User role required.");
            return;
        }

        if ((path.equals("/admin") || path.startsWith("/admin/")) && !"admin".equals(role)) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Admin role required.");
            return;
        }

        chain.doFilter(request, response);
    }

    private boolean isPublicPath(String path) {
        return "/login".equals(path)
                || "/register".equals(path)
                || "/error".equals(path)
                || "/style.css".equals(path)
                || path.startsWith("/js/")
                || path.startsWith("/assets/");
    }
}
