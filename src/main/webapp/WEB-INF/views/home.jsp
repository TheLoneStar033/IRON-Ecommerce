<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, it.unisa.iron.model.Prodotto" %>
<%@ taglib prefix="iron" tagdir="/WEB-INF/tags" %>
<%
    @SuppressWarnings("unchecked")
    List<Prodotto> prodotti = (List<Prodotto>) request.getAttribute("prodotti");
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>IRON &middot; Hardware e componenti PC</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container">
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <div class="section-head">
        <h1>Novità</h1>
        <a href="<%= ctx %>/catalogo">Vedi tutto il catalogo &rarr;</a>
    </div>

    <% if (prodotti == null || prodotti.isEmpty()) { %>
        <p class="empty">Nessun prodotto disponibile al momento.</p>
    <% } else { %>
        <div class="product-grid">
            <% for (Prodotto p : prodotti) { %>
                <iron:productCard prodotto="<%= p %>" ritorno="home"/>
            <% } %>
        </div>
    <% } %>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
