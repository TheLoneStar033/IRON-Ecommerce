<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Pagina non trovata &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<main class="container error-page">
    <p class="error-code">404</p>
    <h1>Pagina non trovata</h1>
    <p>La pagina che cerchi non esiste o è stata spostata.</p>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/home">Torna alla home</a>
</main>
<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
