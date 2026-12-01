<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>User Dashboard · DetectX</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<header>
    <nav>
        <div>
            <h1>&#x1F6E1; DetectX · Customer Portal</h1>
            <p>Signed in as <strong><c:out value="${sessionScope.fullName}"/></strong> (<c:out value="${sessionScope.customerId}"/>)</p>
        </div>
        <div class="nav-actions">
            <button type="button" class="btn secondary nav-btn" id="themeToggle" aria-label="Toggle theme">Theme</button>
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
    <c:if test="${not empty flashError}">
        <div class="alert error"><c:out value="${flashError}"/></div>
    </c:if>
    <div class="layout">
        <section class="card">
            <h2>Analyze transaction</h2>
            <form method="post" action="${pageContext.request.contextPath}/user" data-guard-submit="true">
                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                <label>Customer ID</label>
                <input value="<c:out value='${sessionScope.customerId}'/>" disabled>

                <label for="amount">Amount (INR)</label>
                <input id="amount" name="amount" type="number" min="0.01" max="10000000" step="0.01"
                       value="<c:out value='${amountVal}'/>" placeholder="e.g. 1250.00" required>

                <label for="paymentMethod">Payment method</label>
                <select id="paymentMethod" name="paymentMethod" required>
                    <c:forEach var="pm" items="${paymentMethods}">
                        <option value="<c:out value='${pm}'/>" <c:if test="${pm eq paymentMethodVal}">selected</c:if>>
                            <c:out value="${pm}"/>
                        </option>
                    </c:forEach>
                </select>

                <label for="location">Location</label>
                <select id="location" name="location" required>
                    <c:forEach var="loc" items="${locations}">
                        <option value="<c:out value='${loc.name}'/>" <c:if test="${loc.name eq locationVal}">selected</c:if>>
                            <c:out value="${loc.name}"/> (<c:out value="${loc.riskTier}"/>)
                        </option>
                    </c:forEach>
                </select>

                <div class="preset-row">
                    <button type="button" class="btn secondary preset-btn" data-preset-amount="650" data-preset-method="UPI" data-preset-location="Bengaluru">Low-risk sample</button>
                    <button type="button" class="btn secondary preset-btn" data-preset-amount="75000" data-preset-method="Gift Card" data-preset-location="Unknown / VPN">High-risk sample</button>
                </div>

                <button type="submit">Analyze &amp; Save</button>
            </form>
            <p class="muted">ML uses synthetic sample data for demonstration only.</p>
        </section>

        <section class="card">
            <h2>Your transaction history</h2>
            <div class="tablewrap">
                <table>
                    <thead>
                    <tr>
                        <th>ID</th>
                        <th>Date</th>
                        <th>Amount</th>
                        <th>Method</th>
                        <th>Location</th>
                        <th>Risk</th>
                        <th>Decision</th>
                        <th>Reason</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:choose>
                        <c:when test="${empty tx}">
                            <tr><td colspan="8" class="muted">No transactions submitted yet.</td></tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="t" items="${tx}">
                                <tr>
                                    <td>
                                        <a class="tx-link" href="${pageContext.request.contextPath}/user/result?id=<c:out value='${t.id}'/>">
                                            #<c:out value="${t.id}"/>
                                        </a>
                                    </td>
                                    <td><c:out value="${t.formattedCreatedAt}"/></td>
                                    <td>&#8377;<c:out value="${t.amount}"/></td>
                                    <td><c:out value="${t.paymentMethod}"/></td>
                                    <td><c:out value="${t.location}"/></td>
                                    <td><c:out value="${t.riskScore}"/>/100</td>
                                    <td><span class="pill <c:out value='${t.decision}'/>"><c:out value="${t.decision}"/></span></td>
                                    <td><c:out value="${t.explanation}"/></td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                    </tbody>
                </table>
            </div>
        </section>
    </div>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
