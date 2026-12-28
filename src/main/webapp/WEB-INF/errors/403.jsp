<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Accesso negato &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<main class="container error-page">
    <p class="error-code">403</p>
    <h1>Accesso negato</h1>
    <p>Non hai i permessi necessari per visualizzare questa pagina.</p>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/home">Torna alla home</a>
</main>
<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
