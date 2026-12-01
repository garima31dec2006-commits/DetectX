<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Audit Log · DetectX</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/admin-nav.jspf" %>
<main>
    <section class="card">
        <h2>Security &amp; Operations Audit Log (<c:out value="${total}"/> events)</h2>
        <div class="tablewrap">
            <table>
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Timestamp</th>
                    <th>Actor</th>
                    <th>Action</th>
                    <th>Details</th>
                </tr>
                </thead>
                <tbody>
                <c:choose>
                    <c:when test="${empty entries}">
                        <tr><td colspan="5" class="muted">No audit events recorded yet.</td></tr>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="e" items="${entries}">
                            <tr>
                                <td>#<c:out value="${e.id}"/></td>
                                <td><c:out value="${e.formattedCreatedAt}"/></td>
                                <td><strong><c:out value="${e.actor}"/></strong></td>
                                <td><span class="pill CHECK"><c:out value="${e.action}"/></span></td>
                                <td><c:out value="${e.detail}"/></td>
                            </tr>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
                </tbody>
            </table>
        </div>

        <div class="pagination">
            <span class="muted">Page <c:out value="${page}"/> of <c:out value="${totalPages}"/></span>
            <div class="nav-actions">
                <c:if test="${page > 1}">
                    <a class="btn secondary nav-btn" href="${pageContext.request.contextPath}/admin/audit?page=${page - 1}">Previous</a>
                </c:if>
                <c:if test="${page < totalPages}">
                    <a class="btn secondary nav-btn" href="${pageContext.request.contextPath}/admin/audit?page=${page + 1}">Next</a>
                </c:if>
            </div>
        </div>
    </section>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
