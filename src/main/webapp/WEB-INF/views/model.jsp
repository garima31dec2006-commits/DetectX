<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Model &amp; Metrics · DetectX</title>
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
        <div class="card">CV Accuracy<strong><c:out value="${latestRun.accuracy}"/>%</strong></div>
        <div class="card">Fraud Precision<strong><c:out value="${latestRun.fraudPrecision}"/>%</strong></div>
        <div class="card">Fraud Recall<strong><c:out value="${latestRun.fraudRecall}"/>%</strong></div>
        <div class="card">Fraud F1 / AUC<strong><c:out value="${latestRun.fraudF1}"/>%</strong><span class="muted">ROC AUC: <c:out value="${latestRun.auc}"/></span></div>
    </div>

    <div class="layout">
        <section class="card">
            <h2>Retrain RandomForest</h2>
            <p class="muted">
                Combines <strong><c:out value="${latestRun.seedRows}"/></strong> synthetic seed rows with
                <strong><c:out value="${availableFeedback}"/></strong> analyst-reviewed cases (FRAUD / LEGITIMATE),
                evaluates via 10-fold cross-validation, and updates the live detector.
            </p>
            <form method="post" action="${pageContext.request.contextPath}/admin/model" data-guard-submit="true">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <button type="submit">Retrain &amp; Evaluate Model</button>
            </form>

            <hr>
            <h3>Confusion Matrix (10-fold CV)</h3>
            <div class="tablewrap">
                <table style="min-width:100%">
                    <thead><tr><th>Actual \ Predicted</th><th>Legitimate (0)</th><th>Fraud (1)</th></tr></thead>
                    <tbody>
                    <tr><td><strong>Legitimate (0)</strong></td><td>TN: <c:out value="${latestRun.tn}"/></td><td>FP: <c:out value="${latestRun.fp}"/></td></tr>
                    <tr><td><strong>Fraud (1)</strong></td><td>FN: <c:out value="${latestRun.fn}"/></td><td>TP: <c:out value="${latestRun.tp}"/></td></tr>
                    </tbody>
                </table>
            </div>
        </section>

        <section class="card">
            <h2>Training Run History</h2>
            <div class="tablewrap">
                <table>
                    <thead>
                    <tr>
                        <th>Run</th>
                        <th>Trained At</th>
                        <th>By</th>
                        <th>Rows (Seed + Feedback)</th>
                        <th>Accuracy</th>
                        <th>Precision</th>
                        <th>Recall</th>
                        <th>F1</th>
                        <th>AUC</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="r" items="${runs}">
                        <tr>
                            <td>#<c:out value="${r.id}"/></td>
                            <td><c:out value="${r.formattedTrainedAt}"/></td>
                            <td><c:out value="${r.trainedBy}"/></td>
                            <td><c:out value="${r.totalRows}"/> (<c:out value="${r.seedRows}"/> + <c:out value="${r.feedbackRows}"/>)</td>
                            <td><c:out value="${r.accuracy}"/>%</td>
                            <td><c:out value="${r.fraudPrecision}"/>%</td>
                            <td><c:out value="${r.fraudRecall}"/>%</td>
                            <td><c:out value="${r.fraudF1}"/>%</td>
                            <td><c:out value="${r.auc}"/></td>
                        </tr>
                    </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </div>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
