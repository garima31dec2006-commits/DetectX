package in.guvi.fraud.web;

import in.guvi.fraud.dao.AuditDao;
import in.guvi.fraud.dao.TransactionDao;
import in.guvi.fraud.model.Transaction;
import in.guvi.fraud.util.CsvUtil;
import in.guvi.fraud.util.Validator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * Exports filtered transactions as RFC-4180 CSV with formula-injection neutralization.
 */
@WebServlet("/admin/export")
public class ExportServlet extends HttpServlet {
    private static final int MAX_EXPORT_ROWS = 5000;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        HttpSession session = req.getSession(false);
        String actor = (String) session.getAttribute("username");

        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        AuditDao auditDao = (AuditDao) getServletContext().getAttribute("auditDao");

        String query = Validator.clean(req.getParameter("q"));
        String decision = Validator.clean(req.getParameter("decision"));
        if (decision.isEmpty()) decision = "ALL";
        String review = Validator.clean(req.getParameter("review"));
        if (review.isEmpty()) review = "ALL";

        try {
            List<Transaction> rows = txDao.search(query, decision, review, MAX_EXPORT_ROWS, 0);
            auditDao.log(actor, "CSV_EXPORTED", "Exported " + rows.size() + " rows");

            res.setContentType("text/csv;charset=UTF-8");
            res.setHeader("Content-Disposition", "attachment; filename=\"detectx-transactions.csv\"");
            PrintWriter out = res.getWriter();
            out.println("ID,CustomerID,Amount,PaymentMethod,Location,CreatedAt,RiskScore,MLProbability,Decision,Reviewed,Outcome,ReviewedBy,ReviewNote,Explanation");
            for (Transaction t : rows) {
                out.print(CsvUtil.cell(t.id)); out.print(',');
                out.print(CsvUtil.cell(t.customerId)); out.print(',');
                out.print(CsvUtil.cell(t.amount)); out.print(',');
                out.print(CsvUtil.cell(t.paymentMethod)); out.print(',');
                out.print(CsvUtil.cell(t.location)); out.print(',');
                out.print(CsvUtil.cell(t.createdAt)); out.print(',');
                out.print(CsvUtil.cell(t.riskScore)); out.print(',');
                out.print(CsvUtil.cell(String.format(java.util.Locale.US, "%.4f", t.mlProbability))); out.print(',');
                out.print(CsvUtil.cell(t.decision)); out.print(',');
                out.print(CsvUtil.cell(t.reviewed)); out.print(',');
                out.print(CsvUtil.cell(t.reviewOutcome)); out.print(',');
                out.print(CsvUtil.cell(t.reviewedBy)); out.print(',');
                out.print(CsvUtil.cell(t.reviewNote)); out.print(',');
                out.println(CsvUtil.cell(t.explanation));
            }
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }
}
