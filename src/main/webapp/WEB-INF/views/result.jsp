<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Result #<c:out value="${tx.id}"/> · DetectX</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<header>
    <nav>
        <div>
            <h1>&#x1F6E1; DetectX · Risk Assessment</h1>
            <p>Transaction #<c:out value="${tx.id}"/> · <c:out value="${sessionScope.customerId}"/></p>
        </div>
        <div class="nav-actions">
            <button type="button" class="btn secondary nav-btn" id="themeToggle" aria-label="Toggle theme">Theme</button>
            <a class="btn secondary nav-btn" href="${pageContext.request.contextPath}/user">Dashboard</a>
            <form method="post" action="${pageContext.request.contextPath}/logout" class="inline-form">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <button type="submit" class="btn secondary nav-btn">Logout</button>
            </form>
        </div>
    </nav>
</header>
<main>
    <c:if test="${not empty flashSuccess}">
        <div class="alert success"><c:out value="${flashSuccess}"/></div>
    </c:if>

    <div class="result-grid">
        <section class="card">
            <div class="result-header">
                <div>
                    <span class="muted">Decision</span>
                    <div><span class="pill pill-lg <c:out value='${tx.decision}'/>"><c:out value="${tx.decision}"/></span></div>
                </div>
                <div class="score-badge">
                    <span class="muted">Composite Risk Score</span>
                    <strong><c:out value="${tx.riskScore}"/><span>/100</span></strong>
                </div>
            </div>

            <div class="meter-wrap" aria-label="Risk score meter">
                <div class="meter-track">
                    <div class="meter-fill <c:out value='${tx.decision}'/>" data-score="<c:out value='${tx.riskScore}'/>"></div>
                    <span class="meter-marker" data-pos="<c:out value='${check}'/>" title="CHECK threshold">CHECK (<c:out value="${check}"/>)</span>
                    <span class="meter-marker" data-pos="<c:out value='${review}'/>" title="REVIEW threshold">REVIEW (<c:out value="${review}"/>)</span>
                </div>
            </div>

            <div class="signal-grid">
                <div class="signal-box">
                    <span class="muted">ML Fraud Probability</span>
                    <strong><c:out value="${tx.mlPercent}"/>%</strong>
                </div>
                <div class="signal-box">
                    <span class="muted">1h Velocity</span>
                    <strong><c:out value="${tx.recentCount}"/> prior tx</strong>
                </div>
                <div class="signal-box">
                    <span class="muted">Amount vs Avg</span>
                    <strong><c:out value="${tx.amountRatio}"/>x</strong>
                </div>
                <div class="signal-box">
                    <span class="muted">Context Flags</span>
                    <strong>
                        <c:choose>
                            <c:when test="${tx.night and tx.newLocation}">Night · New Location</c:when>
                            <c:when test="${tx.night}">Late Night</c:when>
                            <c:when test="${tx.newLocation}">New Location</c:when>
                            <c:otherwise>Typical Context</c:otherwise>
                        </c:choose>
                    </strong>
                </div>
            </div>

            <h3>Risk Drivers &amp; Explanation</h3>
            <ul class="reason-list">
                <c:forEach var="r" items="${reasons}">
                    <li><c:out value="${r}"/></li>
                </c:forEach>
            </ul>
        </section>

        <section class="card">
            <h2>Transaction Details</h2>
            <dl class="detail-list">
                <dt>Transaction ID</dt><dd>#<c:out value="${tx.id}"/></dd>
                <dt>Customer ID</dt><dd><c:out value="${tx.customerId}"/></dd>
                <dt>Amount</dt><dd>&#8377;<c:out value="${tx.amount}"/></dd>
                <dt>Payment Method</dt><dd><c:out value="${tx.paymentMethod}"/></dd>
                <dt>Location</dt><dd><c:out value="${tx.location}"/></dd>
                <dt>Timestamp</dt><dd><c:out value="${tx.formattedCreatedAt}"/></dd>
                <dt>Analyst Review</dt>
                <dd>
                    <c:choose>
                        <c:when test="${tx.reviewed}">
                            <span class="pill <c:out value='${tx.reviewOutcome == "FRAUD" ? "REVIEW" : "APPROVED"}'/>">
                                <c:out value="${tx.reviewOutcome}"/>
                            </span>
                            <div class="muted"><c:out value="${tx.reviewNote}"/></div>
                        </c:when>
                        <c:otherwise>
                            <span class="muted">
                                <c:choose>
                                    <c:when test="${tx.decision == 'APPROVED'}">No review required</c:when>
                                    <c:otherwise>Pending analyst review</c:otherwise>
                                </c:choose>
                            </span>
                        </c:otherwise>
                    </c:choose>
                </dd>
            </dl>
            <a class="btn" href="${pageContext.request.contextPath}/user">Analyze another transaction</a>
        </section>
    </div>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
