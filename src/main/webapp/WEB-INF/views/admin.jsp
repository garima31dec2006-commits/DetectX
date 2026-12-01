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
<%@ include file="/WEB-INF/views/admin-nav.jspf" %>
<main>
    <c:if test="${not empty flashSuccess}">
        <div class="alert success"><c:out value="${flashSuccess}"/></div>
    </c:if>
    <c:if test="${not empty flashError}">
        <div class="alert error"><c:out value="${flashError}"/></div>
    </c:if>

    <div class="stats">
        <div class="card">Total Transactions<strong><c:out value="${total}"/></strong></div>
        <div class="card">Flagged Cases<strong><c:out value="${flagged}"/></strong><span class="muted"><c:out value="${pendingFlagged}"/> awaiting review</span></div>
        <div class="card">Reviewed Cases<strong><c:out value="${reviewed}"/></strong></div>
        <div class="card">
            Model Accuracy
            <strong>
                <c:choose>
                    <c:when test="${latestRun != null}"><c:out value="${latestRun.accuracy}"/>%</c:when>
                    <c:otherwise>N/A</c:otherwise>
                </c:choose>
            </strong>
            <span class="muted"><c:out value="${rows}"/> training rows</span>
        </div>
    </div>

    <div id="adminCharts" class="charts-grid" data-stats-url="${pageContext.request.contextPath}/admin/api/stats">
        <section class="card">
            <h3>14-Day Volume vs Flagged</h3>
            <div class="chart-box"><canvas id="trendChart"></canvas></div>
        </section>
        <section class="card">
            <h3>Decision Breakdown</h3>
            <div class="chart-box"><canvas id="decisionChart"></canvas></div>
        </section>
        <section class="card">
            <h3>Risk by Payment Method</h3>
            <div class="chart-box"><canvas id="methodChart"></canvas></div>
        </section>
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
                <p id="thresholdPreview" class="muted"></p>
                <button type="submit">Save thresholds</button>
            </form>

            <hr>
            <h2>Locations &amp; Risk Tiers</h2>
            <form method="post" action="${pageContext.request.contextPath}/admin">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <input type="hidden" name="action" value="location_upsert">
                <label for="locationName">Location name</label>
                <input id="locationName" name="locationName" maxlength="100" placeholder="e.g. Jaipur or Offshore Proxy" required>
                <label for="riskTier">Risk tier</label>
                <select id="riskTier" name="riskTier">
                    <option value="NORMAL">NORMAL</option>
                    <option value="HIGH">HIGH</option>
                </select>
                <button type="submit" class="secondary">Add / Update Location</button>
            </form>
            <div class="tablewrap" style="margin-top:12px">
                <table style="min-width:100%">
                    <thead><tr><th>Location</th><th>Tier</th><th>Action</th></tr></thead>
                    <tbody>
                    <c:forEach var="loc" items="${locations}">
                        <tr>
                            <td><c:out value="${loc.name}"/></td>
                            <td><span class="pill <c:out value='${loc.highRisk ? "REVIEW" : "APPROVED"}'/>"><c:out value="${loc.riskTier}"/></span></td>
                            <td>
                                <form method="post" action="${pageContext.request.contextPath}/admin" class="inline-form"
                                      data-confirm="Remove location '<c:out value="${loc.name}"/>'?">
                                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                    <input type="hidden" name="action" value="location_delete">
                                    <input type="hidden" name="locationName" value="<c:out value='${loc.name}'/>">
                                    <button type="submit" class="secondary btn-sm">Remove</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>

        <section class="card">
            <div class="result-header">
                <h2>Latest flagged queue</h2>
                <a class="btn secondary nav-btn" href="${pageContext.request.contextPath}/admin/cases?decision=FLAGGED">View all cases</a>
            </div>
            <div class="tablewrap">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Customer</th>
                        <th>Amount</th>
                        <th>Risk</th>
                        <th>Decision</th>
                        <th>Status</th>
                        <th>Action</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="t" items="${tx}">
                        <tr>
                            <td>
                                <a class="tx-link" href="${pageContext.request.contextPath}/admin/case?id=<c:out value='${t.id}'/>">
                                    #<c:out value="${t.id}"/>
                                </a>
                            </td>
                            <td><c:out value="${t.customerId}"/></td>
                            <td>&#8377;<c:out value="${t.amount}"/></td>
                            <td><c:out value="${t.riskScore}"/>/100</td>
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
                                <a class="btn secondary btn-sm" href="${pageContext.request.contextPath}/admin/case?id=<c:out value='${t.id}'/>">Inspect</a>
                            </td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </div>
</main>
<script src="${pageContext.request.contextPath}/js/chart.umd.min.js"></script>
<script src="${pageContext.request.contextPath}/js/admin-charts.js"></script>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
