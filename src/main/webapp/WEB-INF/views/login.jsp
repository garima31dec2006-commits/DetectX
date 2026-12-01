<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Sign in · DetectX</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<header>
    <nav>
        <div>
            <h1>&#x1F6E1; DetectX</h1>
            <p>AI-Powered Transaction Fraud Detection</p>
        </div>
    </nav>
</header>
<main class="auth-main">
    <section class="card auth-card">
        <h2>Sign in</h2>
        <c:if test="${not empty flashSuccess}">
            <div class="alert success"><c:out value="${flashSuccess}"/></div>
        </c:if>
        <c:if test="${not empty error}">
            <div class="alert error"><c:out value="${error}"/></div>
        </c:if>
        <form method="post" action="${pageContext.request.contextPath}/login" novalidate>
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <label for="username">Username</label>
            <input id="username" name="username" value="<c:out value='${usernameVal}'/>" autocomplete="username" required>
            <label for="password">Password</label>
            <input id="password" type="password" name="password" autocomplete="current-password" required>
            <button type="submit">Sign in</button>
        </form>
        <p class="auth-footer">
            New customer? <a href="${pageContext.request.contextPath}/register">Create an account</a>
        </p>
    </section>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
