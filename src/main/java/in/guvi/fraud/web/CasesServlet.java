package in.guvi.fraud.web;

import in.guvi.fraud.dao.TransactionDao;
import in.guvi.fraud.util.Flash;
import in.guvi.fraud.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Searchable, filterable, paginated transaction and case queue for analysts.
 */
@WebServlet("/admin/cases")
public class CasesServlet extends HttpServlet {
    private static final int PAGE_SIZE = 20;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        Flash.consume(req);
        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");

        String query = Validator.clean(req.getParameter("q"));
        String decision = Validator.clean(req.getParameter("decision"));
        if (decision.isEmpty()) decision = "ALL";
        String review = Validator.clean(req.getParameter("review"));
        if (review.isEmpty()) review = "ALL";

        int page = 1;
        String pageParam = Validator.clean(req.getParameter("page"));
        if (!pageParam.isEmpty()) {
            try {
                page = Math.max(1, Integer.parseInt(pageParam));
            } catch (NumberFormatException ignored) {
                page = 1;
            }
        }

        try {
            long totalMatching = txDao.countSearch(query, decision, review);
            int totalPages = Math.max(1, (int) Math.ceil(totalMatching / (double) PAGE_SIZE));
            if (page > totalPages) page = totalPages;
            int offset = (page - 1) * PAGE_SIZE;

            req.setAttribute("tx", txDao.search(query, decision, review, PAGE_SIZE, offset));
            req.setAttribute("totalMatching", totalMatching);
            req.setAttribute("page", page);
            req.setAttribute("totalPages", totalPages);
            req.setAttribute("q", query);
            req.setAttribute("decision", decision);
            req.setAttribute("review", review);
            req.getRequestDispatcher("/WEB-INF/views/cases.jsp").forward(req, res);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
