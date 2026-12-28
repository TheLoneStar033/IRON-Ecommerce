<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, it.unisa.iron.model.Prodotto, it.unisa.iron.model.Categoria,
                 it.unisa.iron.model.util.HtmlUtil" %>
<%@ taglib prefix="iron" tagdir="/WEB-INF/tags" %>
<%
    @SuppressWarnings("unchecked")
    List<Prodotto> prodotti = (List<Prodotto>) request.getAttribute("prodotti");
    String titolo = (String) request.getAttribute("titolo");
    String q = (String) request.getAttribute("q");
    String ordine = (String) request.getAttribute("ordine");
    Categoria categoria = (Categoria) request.getAttribute("categoria");
    String ctx = request.getContextPath();
    String[][] opzioniOrdine = {
        {"nome", "Nome (A-Z)"}, {"prezzo_asc", "Prezzo crescente"},
        {"prezzo_desc", "Prezzo decrescente"}, {"novita", "Novità"}
    };
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title><%= HtmlUtil.escape(titolo) %> &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container">
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <div class="section-head">
        <div>
            <h1><%= HtmlUtil.escape(titolo) %></h1>
            <p class="small"><%= prodotti.size() %> <%= prodotti.size() == 1 ? "prodotto" : "prodotti" %></p>
        </div>

        <%-- GET form: keeps category/search, changes only the order. JS submits on change. --%>
        <form action="<%= ctx %>/catalogo" method="get" class="sort-form">
            <% if (categoria != null) { %>
                <input type="hidden" name="categoria" value="<%= categoria.getIdCategoria() %>">
            <% } else if (q != null && !q.isEmpty()) { %>
                <input type="hidden" name="q" value="<%= HtmlUtil.escape(q) %>">
            <% } %>
            <label for="ordine">Ordina per</label>
            <select id="ordine" name="ordine" class="js-autosubmit">
                <% for (String[] o : opzioniOrdine) { %>
                    <option value="<%= o[0] %>" <%= o[0].equals(ordine) ? "selected" : "" %>><%= o[1] %></option>
                <% } %>
            </select>
            <noscript><button type="submit" class="btn btn-small">Ordina</button></noscript>
        </form>
    </div>

    <% if (prodotti.isEmpty()) { %>
        <p class="empty">
            <% if (q != null && !q.isEmpty()) { %>
                Nessun prodotto trovato. Prova con un'altra parola o
                <a href="<%= ctx %>/catalogo">sfoglia tutto il catalogo</a>.
            <% } else { %>
                Nessun prodotto in questa categoria al momento.
            <% } %>
        </p>
    <% } else { %>
        <div class="product-grid">
            <% for (Prodotto p : prodotti) { %>
                <iron:productCard prodotto="<%= p %>" ritorno="catalogo"/>
            <% } %>
        </div>
    <% } %>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
