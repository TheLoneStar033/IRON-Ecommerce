<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, it.unisa.iron.model.Prodotto, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    @SuppressWarnings("unchecked")
    List<Prodotto> prodotti = (List<Prodotto>) request.getAttribute("prodotti");
    String ctx = request.getContextPath();
    if (prodotti == null) {                       // JSP opened directly: go through the servlet
        response.sendRedirect(ctx + "/admin/prodotti");
        return;
    }
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Gestione prodotti &middot; IRON Admin</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>

<main class="container">
    <jsp:include page="/WEB-INF/fragments/admin-nav.jsp"><jsp:param name="sezione" value="prodotti"/></jsp:include>
    <div class="section-head">
        <h1>Gestione prodotti</h1>
        <a class="btn btn-primary" href="<%= ctx %>/admin/prodotti?azione=nuovo">+ Nuovo prodotto</a>
    </div>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <% if (prodotti.isEmpty()) { %>
        <p class="empty">Nessun prodotto nel catalogo.</p>
    <% } else { %>
    <div class="table-wrap">
        <table class="table">
            <thead>
                <tr><th>ID</th><th><span class="visually-hidden">Immagine</span></th><th>Nome</th><th>Prezzo netto</th><th>IVA</th><th>Al pubblico</th><th>Disp.</th><th>Azioni</th></tr>
            </thead>
            <tbody>
            <% for (Prodotto p : prodotti) { %>
                <tr>
                    <td><%= p.getIdProdotto() %></td>
                    <td><% if (p.getImmagine() != null) { %><img class="thumb" src="<%= ctx %>/<%= HtmlUtil.escape(p.getImmagine()) %>" alt=""><% } %></td>
                    <td><a href="<%= ctx %>/prodotto?id=<%= p.getIdProdotto() %>"><%= HtmlUtil.escape(p.getNome()) %></a></td>
                    <td><%= FormatUtil.euro(p.getPrezzo()) %></td>
                    <td><%= FormatUtil.percentuale(p.getIva()) %></td>
                    <td><%= FormatUtil.euro(p.getPrezzoIvato()) %></td>
                    <td><%= p.getDisponibilita() %></td>
                    <td class="order-actions">
                        <a class="btn btn-small" href="<%= ctx %>/admin/prodotti?azione=modifica&amp;id=<%= p.getIdProdotto() %>">Modifica</a>
                        <%-- Inline confirmation (no browser confirm()/alert()): see js/app.js --%>
                        <div class="confirm-delete">
                            <button type="button" class="btn btn-small btn-danger js-confirm-open">Elimina</button>
                            <form action="<%= ctx %>/admin/prodotti" method="post" class="confirm-box" hidden>
                                <input type="hidden" name="action" value="elimina">
                                <input type="hidden" name="id" value="<%= p.getIdProdotto() %>">
                                <span>Eliminare &laquo;<%= HtmlUtil.escape(p.getNome()) %>&raquo;?</span>
                                <button type="submit" class="btn btn-danger">Conferma</button>
                                <button type="button" class="btn js-confirm-cancel">Annulla</button>
                            </form>
                        </div>
                    </td>
                </tr>
            <% } %>
            </tbody>
        </table>
    </div>
    <% } %>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
