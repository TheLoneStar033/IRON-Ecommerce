<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%
    // Log the cause server-side; never show stack traces to the user.
    if (exception != null) {
        application.log("Errore 500 su " + request.getAttribute("javax.servlet.error.request_uri"), exception);
    }
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Errore del server &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<main class="container error-page">
    <p class="error-code">500</p>
    <h1>Si è verificato un errore</h1>
    <p>Qualcosa è andato storto. Riprova tra qualche istante.</p>
    <a class="btn btn-primary" href="${pageContext.request.contextPath}/home">Torna alla home</a>
</main>
<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
