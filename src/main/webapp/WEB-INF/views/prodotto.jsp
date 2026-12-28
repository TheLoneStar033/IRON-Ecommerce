<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="it.unisa.iron.model.Prodotto, it.unisa.iron.model.Categoria, it.unisa.iron.model.Carrello,
                 it.unisa.iron.control.SessionKeys, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    Prodotto p = (Prodotto) request.getAttribute("prodotto");
    Categoria categoria = (Categoria) request.getAttribute("categoria");
    Carrello carrello = (Carrello) session.getAttribute(SessionKeys.CARRELLO);
    int nelCarrello = carrello == null ? 0 : carrello.getQuantita(p.getIdProdotto());
    int massimo = Math.min(p.getDisponibilita(), Carrello.MAX_QUANTITA) - nelCarrello;
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title><%= HtmlUtil.escape(p.getNome()) %> &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container">
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <nav class="breadcrumb" aria-label="Percorso">
        <a href="<%= ctx %>/home">Home</a> &rsaquo;
        <% if (categoria != null) { %>
            <a href="<%= ctx %>/catalogo?categoria=<%= categoria.getIdCategoria() %>"><%= HtmlUtil.escape(categoria.getNome()) %></a> &rsaquo;
        <% } else { %>
            <a href="<%= ctx %>/catalogo">Catalogo</a> &rsaquo;
        <% } %>
        <span aria-current="page"><%= HtmlUtil.escape(p.getNome()) %></span>
    </nav>

    <article class="product-detail">
        <div class="product-detail-img">
            <% if (p.getImmagine() != null && !p.getImmagine().isEmpty()) { %>
                <img src="<%= ctx %>/<%= HtmlUtil.escape(p.getImmagine()) %>" alt="<%= HtmlUtil.escape(p.getNome()) %>">
            <% } else { %>
                <div class="img-placeholder img-placeholder-large" aria-hidden="true">IRON</div>
            <% } %>
        </div>

        <div class="product-detail-info">
            <h1><%= HtmlUtil.escape(p.getNome()) %></h1>
            <p class="price price-large"><%= FormatUtil.euro(p.getPrezzoIvato()) %></p>
            <p class="small">
                IVA <%= FormatUtil.percentuale(p.getIva()) %> inclusa
                (prezzo netto <%= FormatUtil.euro(p.getPrezzo()) %>)
            </p>

            <% if (p.getDisponibilita() <= 0) { %>
                <p class="badge badge-out">Non disponibile</p>
            <% } else if (p.getDisponibilita() <= 5) { %>
                <p class="stock stock-low">Ultimi <%= p.getDisponibilita() %> pezzi disponibili</p>
            <% } else { %>
                <p class="stock stock-ok">Disponibile</p>
            <% } %>

            <% if (nelCarrello > 0) { %>
                <p class="small">Hai già <%= nelCarrello %> <%= nelCarrello == 1 ? "pezzo" : "pezzi" %> nel
                    <a href="<%= ctx %>/carrello">carrello</a>.</p>
            <% } %>

            <% if (massimo > 0) { %>
                <form action="<%= ctx %>/carrello" method="post" class="add-to-cart">
                    <input type="hidden" name="action" value="aggiungi">
                    <input type="hidden" name="id" value="<%= p.getIdProdotto() %>">
                    <input type="hidden" name="ritorno" value="prodotto">
                    <label for="quantita">Quantità</label>
                    <input type="number" id="quantita" name="quantita" value="1" min="1" max="<%= massimo %>" required>
                    <button type="submit" class="btn btn-primary">Aggiungi al carrello</button>
                </form>
            <% } else if (p.getDisponibilita() > 0) { %>
                <p class="small">Hai già nel carrello tutti i pezzi disponibili.</p>
            <% } %>

            <% if (p.getDescrizione() != null && !p.getDescrizione().isEmpty()) { %>
                <h2>Descrizione</h2>
                <p class="description"><%= HtmlUtil.escape(p.getDescrizione()) %></p>
            <% } %>
        </div>
    </article>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
