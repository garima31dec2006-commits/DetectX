<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width,initial-scale=1">
    <title>Error <c:out value="${statusCode}"/> · DetectX</title>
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
        <h2>HTTP <c:out value="${statusCode}"/> · <c:out value="${errorTitle}"/></h2>
        <div class="alert error"><c:out value="${errorDetail}"/></div>
        <a class="btn secondary" href="${pageContext.request.contextPath}/">Return to home</a>
    </section>
</main>
</body>
</html>
