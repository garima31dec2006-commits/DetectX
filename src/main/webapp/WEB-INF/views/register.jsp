<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Register · DetectX</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/style.css">
</head>
<body>
<header>
    <nav>
        <div>
            <h1>&#x1F6E1; DetectX</h1>
            <p>Create a customer account</p>
        </div>
    </nav>
</header>
<main class="auth-main">
    <section class="card auth-card">
        <h2>Create account</h2>
        <c:if test="${not empty error}">
            <div class="alert error"><c:out value="${error}"/></div>
        </c:if>
        <form method="post" action="${pageContext.request.contextPath}/register">
            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
            <label for="fullName">Full name</label>
            <input id="fullName" name="fullName" value="<c:out value='${fullNameVal}'/>" maxlength="80" required>
            <label for="username">Username</label>
            <input id="username" name="username" value="<c:out value='${usernameVal}'/>" maxlength="40" pattern="[a-zA-Z0-9._-]{3,40}" required>
            <label for="password">Password (min 6 characters)</label>
            <input id="password" type="password" name="password" minlength="6" maxlength="100" required>
            <label for="confirmPassword">Confirm password</label>
            <input id="confirmPassword" type="password" name="confirmPassword" minlength="6" maxlength="100" required>
            <button type="submit">Create account</button>
        </form>
        <p class="auth-footer">
            Already registered? <a href="${pageContext.request.contextPath}/login">Sign in</a>
        </p>
    </section>
</main>
<script src="${pageContext.request.contextPath}/js/app.js"></script>
</body>
</html>
