package in.guvi.fraud.web;

import in.guvi.fraud.dao.TransactionDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

/**
 * JSON endpoint serving chart data for the admin dashboard.
 */
@WebServlet("/admin/api/stats")
public class StatsApiServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException, ServletException {
        TransactionDao txDao = (TransactionDao) getServletContext().getAttribute("dao");
        try {
            List<Map<String, Object>> daily = txDao.dailyTrend(14);
            long approved = txDao.countByDecision("APPROVED");
            long check = txDao.countByDecision("CHECK");
            long review = txDao.countByDecision("REVIEW");
            List<Map<String, Object>> methods = txDao.paymentMethodStats();

            res.setContentType("application/json;charset=UTF-8");
            PrintWriter out = res.getWriter();
            StringBuilder sb = new StringBuilder(1024);
            sb.append("{\"daily\":[");
            for (int i = 0; i < daily.size(); i++) {
                if (i > 0) sb.append(',');
                Map<String, Object> d = daily.get(i);
                sb.append("{\"date\":\"").append(escJson(String.valueOf(d.get("date"))))
                  .append("\",\"total\":").append(d.get("total"))
                  .append(",\"flagged\":").append(d.get("flagged")).append('}');
            }
            sb.append("],\"decisions\":{\"APPROVED\":").append(approved)
              .append(",\"CHECK\":").append(check)
              .append(",\"REVIEW\":").append(review).append('}');

            sb.append(",\"paymentMethods\":[");
            for (int i = 0; i < methods.size(); i++) {
                if (i > 0) sb.append(',');
                Map<String, Object> m = methods.get(i);
                sb.append("{\"method\":\"").append(escJson(String.valueOf(m.get("method"))))
                  .append("\",\"total\":").append(m.get("total"))
                  .append(",\"flagged\":").append(m.get("flagged"))
                  .append(",\"avgRisk\":").append(m.get("avgRisk")).append('}');
            }
            sb.append("]}");
            out.print(sb);
        } catch (Exception e) {
            throw new ServletException(e);
        }
    }

    private String escJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }
}
