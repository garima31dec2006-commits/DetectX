package in.guvi.fraud.web.filter;

import in.guvi.fraud.util.Csrf;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Enforces CSRF token validation on all state-changing POST requests and exposes csrfToken to views.
 */
public class CsrfFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        boolean isStatic = path.equals("/style.css") || path.startsWith("/js/") || path.startsWith("/assets/");

        if (!isStatic) {
            if ("POST".equalsIgnoreCase(req.getMethod()) && !"/error".equals(path)) {
                if (!Csrf.isValid(req)) {
                    res.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or expired security token. Please reload and try again.");
                    return;
                }
            }
            req.setAttribute("csrfToken", Csrf.token(req));
        }

        chain.doFilter(request, response);
    }
}
