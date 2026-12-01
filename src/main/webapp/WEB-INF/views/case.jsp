<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Case #<c:out value="${tx.id}"/> · DetectX</title>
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

    <div class="pagination" style="margin-top:0; margin-bottom:16px">
        <a class="btn secondary nav-btn" href="${pageContext.request.contextPath}/admin/cases">&larr; All cases</a>
        <div class="nav-actions">
            <c:if test="${newerId > 0}">
                <a class="btn secondary nav-btn" href="${pageContext.request.contextPath}/admin/case?id=<c:out value='${newerId}'/>">&larr; Newer (#<c:out value="${newerId}"/>)</a>
            </c:if>
            <c:if test="${olderId > 0}">
                <a class="btn secondary nav-btn" href="${pageContext.request.contextPath}/admin/case?id=<c:out value='${olderId}'/>">Older (#<c:out value="${olderId}"/>) &rarr;</a>
            </c:if>
        </div>
    </div>

    <div class="result-grid">
        <section class="card">
            <div class="result-header">
                <div>
                    <h2>Case #<c:out value="${tx.id}"/></h2>
                    <span class="pill pill-lg <c:out value='${tx.decision}'/>"><c:out value="${tx.decision}"/></span>
                </div>
                <div class="score-badge">
                    <span class="muted">Risk Score</span>
                    <strong><c:out value="${tx.riskScore}"/><span>/100</span></strong>
                </div>
            </div>

            <div class="meter-wrap">
                <div class="meter-track">
                    <div class="meter-fill <c:out value='${tx.decision}'/>" data-score="<c:out value='${tx.riskScore}'/>"></div>
                    <span class="meter-marker" data-pos="<c:out value='${check}'/>">CHECK (<c:out value="${check}"/>)</span>
                    <span class="meter-marker" data-pos="<c:out value='${review}'/>">REVIEW (<c:out value="${review}"/>)</span>
                </div>
            </div>

            <div class="signal-grid">
                <div class="signal-box"><span class="muted">ML Probability</span><strong><c:out value="${tx.mlPercent}"/>%</strong></div>
                <div class="signal-box"><span class="muted">1h Velocity</span><strong><c:out value="${tx.recentCount}"/> prior</strong></div>
                <div class="signal-box"><span class="muted">Amount Ratio</span><strong><c:out value="${tx.amountRatio}"/>x</strong></div>
                <div class="signal-box"><span class="muted">Night / New Loc</span><strong><c:out value="${tx.night}"/> / <c:out value="${tx.newLocation}"/></strong></div>
            </div>

            <h3>Triggered Indicators</h3>
            <ul class="reason-list">
                <c:forEach var="r" items="${reasons}">
                    <li><c:out value="${r}"/></li>
                </c:forEach>
            </ul>

            <hr>
            <h3>Transaction Metadata</h3>
            <dl class="detail-list">
                <dt>Customer ID</dt><dd><c:out value="${tx.customerId}"/></dd>
                <dt>Amount</dt><dd>&#8377;<c:out value="${tx.amount}"/></dd>
                <dt>Payment Method</dt><dd><c:out value="${tx.paymentMethod}"/></dd>
                <dt>Location</dt><dd><c:out value="${tx.location}"/></dd>
                <dt>Created At</dt><dd><c:out value="${tx.formattedCreatedAt}"/></dd>
            </dl>
        </section>

        <section class="card">
            <h2>Analyst Review</h2>
            <c:if test="${tx.reviewed}">
                <div class="alert success">
                    Reviewed as <strong><c:out value="${tx.reviewOutcome}"/></strong> by
                    <strong><c:out value="${tx.reviewedBy}"/></strong>
                    on <c:out value="${tx.formattedReviewedAt}"/>.
                </div>
            </c:if>

            <form method="post" action="${pageContext.request.contextPath}/admin/case" data-guard-submit="true">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="id" value="<c:out value='${tx.id}'/>">

                <label for="outcome">Outcome (used for supervised retraining)</label>
                <select id="outcome" name="outcome" required>
                    <option value="LEGITIMATE" <c:if test="${tx.reviewOutcome == 'LEGITIMATE'}">selected</c:if>>LEGITIMATE (False alarm / Genuine)</option>
                    <option value="FRAUD" <c:if test="${tx.reviewOutcome == 'FRAUD'}">selected</c:if>>FRAUD (Confirmed fraudulent)</option>
                </select>

                <label for="note">Review Note</label>
                <textarea id="note" name="note" rows="4" maxlength="500" placeholder="Add verification details or reason..."><c:out value="${tx.reviewNote}"/></textarea>

                <button type="submit"><c:out value="${tx.reviewed ? 'Update Review' : 'Save Review'}"/></button>
            </form>
        </section>
    </div>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
