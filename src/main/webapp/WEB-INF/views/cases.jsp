<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Cases Explorer · DetectX</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/admin-nav.jspf" %>
<main>
    <c:if test="${not empty flashSuccess}">
        <div class="alert success"><c:out value="${flashSuccess}"/></div>
    </c:if>
    <c:if test="${not empty flashError}">
        <div class="alert error"><c:out value="${flashError}"/></div>
    </c:if>

    <section class="card">
        <c:url var="exportUrl" value="/admin/export">
            <c:param name="q" value="${q}"/>
            <c:param name="decision" value="${decision}"/>
            <c:param name="review" value="${review}"/>
        </c:url>
        <div class="result-header">
            <h2>Transactions &amp; Cases (<c:out value="${totalMatching}"/> matching)</h2>
            <a class="btn secondary nav-btn" href="${exportUrl}">Export CSV</a>
        </div>

        <form method="get" action="${pageContext.request.contextPath}/admin/cases" class="filter-bar">
            <div>
                <label for="q">Search (Customer, Location, Method, Note)</label>
                <input id="q" name="q" value="<c:out value='${q}'/>" placeholder="Search...">
            </div>
            <div>
                <label for="decision">Decision</label>
                <select id="decision" name="decision">
                    <option value="ALL" <c:if test="${decision == 'ALL'}">selected</c:if>>All Decisions</option>
                    <option value="FLAGGED" <c:if test="${decision == 'FLAGGED'}">selected</c:if>>All Flagged (CHECK + REVIEW)</option>
                    <option value="REVIEW" <c:if test="${decision == 'REVIEW'}">selected</c:if>>REVIEW</option>
                    <option value="CHECK" <c:if test="${decision == 'CHECK'}">selected</c:if>>CHECK</option>
                    <option value="APPROVED" <c:if test="${decision == 'APPROVED'}">selected</c:if>>APPROVED</option>
                </select>
            </div>
            <div>
                <label for="review">Review Status</label>
                <select id="review" name="review">
                    <option value="ALL" <c:if test="${review == 'ALL'}">selected</c:if>>All</option>
                    <option value="UNREVIEWED" <c:if test="${review == 'UNREVIEWED'}">selected</c:if>>Unreviewed</option>
                    <option value="REVIEWED" <c:if test="${review == 'REVIEWED'}">selected</c:if>>Reviewed</option>
                    <option value="FRAUD" <c:if test="${review == 'FRAUD'}">selected</c:if>>Outcome: FRAUD</option>
                    <option value="LEGITIMATE" <c:if test="${review == 'LEGITIMATE'}">selected</c:if>>Outcome: LEGITIMATE</option>
                </select>
            </div>
            <button type="submit">Apply</button>
            <a class="btn secondary" href="${pageContext.request.contextPath}/admin/cases">Reset</a>
        </form>

        <div class="tablewrap">
            <table>
                <thead>
                <tr>
                    <th>ID</th>
                    <th>Timestamp</th>
                    <th>Customer</th>
                    <th>Amount</th>
                    <th>Method</th>
                    <th>Location</th>
                    <th>Risk</th>
                    <th>Decision</th>
                    <th>Review</th>
                    <th>Action</th>
                </tr>
                </thead>
                <tbody>
                <c:choose>
                    <c:when test="${empty tx}">
                        <tr><td colspan="10" class="muted">No transactions match the current filters.</td></tr>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="t" items="${tx}">
                            <tr>
                                <td>
                                    <a class="tx-link" href="${pageContext.request.contextPath}/admin/case?id=<c:out value='${t.id}'/>">
                                        #<c:out value="${t.id}"/>
                                    </a>
                                </td>
                                <td><c:out value="${t.formattedCreatedAt}"/></td>
                                <td><c:out value="${t.customerId}"/></td>
                                <td>&#8377;<c:out value="${t.amount}"/></td>
                                <td><c:out value="${t.paymentMethod}"/></td>
                                <td><c:out value="${t.location}"/></td>
                                <td><c:out value="${t.riskScore}"/></td>
                                <td><span class="pill <c:out value='${t.decision}'/>"><c:out value="${t.decision}"/></span></td>
                                <td>
                                    <c:choose>
                                        <c:when test="${t.reviewed}">
                                            <span class="pill <c:out value='${t.reviewOutcome == "FRAUD" ? "REVIEW" : "APPROVED"}'/>">
                                                <c:out value="${t.reviewOutcome}"/>
                                            </span>
                                        </c:when>
                                        <c:otherwise><span class="muted">Pending</span></c:otherwise>
                                    </c:choose>
                                </td>
                                <td>
                                    <a class="btn secondary btn-sm" href="${pageContext.request.contextPath}/admin/case?id=<c:out value='${t.id}'/>">Open</a>
                                </td>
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
                    <c:url var="prevUrl" value="/admin/cases">
                        <c:param name="q" value="${q}"/>
                        <c:param name="decision" value="${decision}"/>
                        <c:param name="review" value="${review}"/>
                        <c:param name="page" value="${page - 1}"/>
                    </c:url>
                    <a class="btn secondary nav-btn" href="${prevUrl}">Previous</a>
                </c:if>
                <c:if test="${page < totalPages}">
                    <c:url var="nextUrl" value="/admin/cases">
                        <c:param name="q" value="${q}"/>
                        <c:param name="decision" value="${decision}"/>
                        <c:param name="review" value="${review}"/>
                        <c:param name="page" value="${page + 1}"/>
                    </c:url>
                    <a class="btn secondary nav-btn" href="${nextUrl}">Next</a>
                </c:if>
            </div>
        </div>
    </section>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
