package in.guvi.fraud.web;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Renders safe, friendly error pages without exposing internal stack traces.
 */
@WebServlet("/error")
public class ErrorServlet extends HttpServlet {

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Integer status = (Integer) req.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int code = status == null ? 500 : status;
        String customMsg = (String) req.getAttribute(RequestDispatcher.ERROR_MESSAGE);

        String title;
        String detail;
        switch (code) {
            case 400 -> {
                title = "Bad Request";
                detail = nonEmpty(customMsg, "The submitted request could not be processed.");
            }
            case 403 -> {
                title = "Access Denied";
                detail = nonEmpty(customMsg, "You do not have permission or a valid security token for this action.");
            }
            case 404 -> {
                title = "Page Not Found";
                detail = "The requested page or resource does not exist.";
            }
            case 405 -> {
                title = "Method Not Allowed";
                detail = "This endpoint requires a different HTTP method.";
            }
            default -> {
                title = "Unexpected Server Error";
                detail = "An internal error occurred while processing your request. Please try again.";
            }
        }

        res.setStatus(code);
        req.setAttribute("statusCode", code);
        req.setAttribute("errorTitle", title);
        req.setAttribute("errorDetail", detail);
        req.getRequestDispatcher("/WEB-INF/views/error.jsp").forward(req, res);
    }

    private String nonEmpty(String msg, String fallback) {
        return (msg != null && !msg.isBlank()) ? msg : fallback;
    }
}
