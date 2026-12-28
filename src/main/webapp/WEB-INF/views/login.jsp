<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" import="it.unisa.iron.model.util.HtmlUtil" %>
<%
    String email = (String) request.getAttribute("email");
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Accedi &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container narrow">
    <h1>Accedi</h1>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <form action="${pageContext.request.contextPath}/login" method="post" class="form">
        <label for="email">Email</label>
        <input type="email" id="email" name="email" required autocomplete="email"
               value="<%= HtmlUtil.escape(email) %>">

        <label for="password">Password</label>
        <input type="password" id="password" name="password" required autocomplete="current-password">

        <button type="submit" class="btn btn-primary">Accedi</button>
    </form>
    <p>Non hai un account? <a href="${pageContext.request.contextPath}/registrazione">Registrati</a></p>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
