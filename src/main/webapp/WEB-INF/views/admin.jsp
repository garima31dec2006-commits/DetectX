<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Admin Dashboard · DetectX</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<header>
    <nav>
        <div>
            <h1>&#x1F6E1; DetectX · Admin Console</h1>
            <p>Configuration · Detection reports · Case review</p>
        </div>
        <form method="post" action="${pageContext.request.contextPath}/logout" class="inline-form">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <button type="submit" class="btn secondary nav-btn">Logout</button>
        </form>
    </nav>
</header>
<main>
    <c:if test="${not empty flashSuccess}">
        <div class="alert success"><c:out value="${flashSuccess}"/></div>
    </c:if>
    <c:if test="${not empty flashError}">
        <div class="alert error"><c:out value="${flashError}"/></div>
    </c:if>
    <div class="stats">
        <div class="card">Total<strong><c:out value="${total}"/></strong></div>
        <div class="card">Flagged<strong><c:out value="${flagged}"/></strong></div>
        <div class="card">Reviewed<strong><c:out value="${reviewed}"/></strong></div>
        <div class="card">Training rows<strong><c:out value="${rows}"/></strong></div>
    </div>
    <div class="layout">
        <section class="card">
            <h2>Detection settings</h2>
            <form method="post" action="${pageContext.request.contextPath}/admin">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="settings">
                <label for="check">CHECK threshold</label>
                <input id="check" name="check" type="number" min="1" max="99" value="<c:out value='${check}'/>" required>
                <label for="review">REVIEW threshold</label>
                <input id="review" name="review" type="number" min="2" max="100" value="<c:out value='${review}'/>" required>
                <button type="submit">Save thresholds</button>
            </form>
            <hr>
            <h2>Algorithm management</h2>
            <p class="muted">Retrains Weka RandomForest on the bundled synthetic dataset.</p>
            <form method="post" action="${pageContext.request.contextPath}/admin">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="retrain">
                <button type="submit" class="secondary">Retrain model</button>
            </form>
        </section>

        <section class="card">
            <h2>Flagged cases</h2>
            <div class="tablewrap">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Customer</th>
                        <th>Amount</th>
                        <th>Risk</th>
                        <th>Decision</th>
                        <th>Reason</th>
                        <th>Review</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="t" items="${tx}">
                        <tr>
                            <td>#<c:out value="${t.id}"/></td>
                            <td><c:out value="${t.customerId}"/></td>
                            <td>&#8377;<c:out value="${t.amount}"/></td>
                            <td><c:out value="${t.riskScore}"/></td>
                            <td><span class="pill <c:out value='${t.decision}'/>"><c:out value="${t.decision}"/></span></td>
                            <td><c:out value="${t.explanation}"/></td>
                            <td>
                                <c:choose>
                                    <c:when test="${not t.reviewed}">
                                        <form method="post" action="${pageContext.request.contextPath}/admin">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="action" value="review">
                                            <input type="hidden" name="id" value="<c:out value='${t.id}'/>">
                                            <select name="outcome" required>
                                                <option value="LEGITIMATE">LEGITIMATE</option>
                                                <option value="FRAUD">FRAUD</option>
                                            </select>
                                            <input name="note" placeholder="Review note" maxlength="500">
                                            <button type="submit">Mark reviewed</button>
                                        </form>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="pill <c:out value='${t.reviewOutcome == "FRAUD" ? "REVIEW" : "APPROVED"}'/>">
                                            <c:out value="${t.reviewOutcome}"/>
                                        </span>
                                        <div class="muted"><c:out value="${t.reviewNote}"/></div>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </div>
</main>
</body>
</html>
