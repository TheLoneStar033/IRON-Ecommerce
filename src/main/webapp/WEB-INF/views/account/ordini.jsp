<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, it.unisa.iron.model.Ordine, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    @SuppressWarnings("unchecked")
    List<Ordine> ordini = (List<Ordine>) request.getAttribute("ordini");
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>I miei ordini &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container">
    <h1>I miei ordini</h1>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <% if (ordini.isEmpty()) { %>
        <p class="empty">Non hai ancora effettuato ordini.</p>
        <a class="btn btn-primary" href="<%= ctx %>/catalogo">Inizia a fare acquisti</a>
    <% } else { %>
        <div class="table-wrap">
            <table class="table orders-table">
                <thead><tr><th>Ordine</th><th>Data</th><th>Articoli</th><th>Totale</th><th>Stato</th><th><span class="visually-hidden">Azioni</span></th></tr></thead>
                <tbody>
                <% for (Ordine o : ordini) { %>
                    <tr>
                        <td data-label="Ordine"><a href="<%= ctx %>/account/ordine?id=<%= o.getIdOrdine() %>">#<%= o.getIdOrdine() %></a></td>
                        <td data-label="Data"><%= FormatUtil.dataOra(o.getDataOrdine()) %></td>
                        <td data-label="Articoli"><%= o.getNumeroArticoli() %></td>
                        <td data-label="Totale"><strong><%= FormatUtil.euro(o.getTotale()) %></strong></td>
                        <td data-label="Stato"><span class="status status-<%= o.getStato().name().toLowerCase() %>"><%= FormatUtil.stato(o.getStato()) %></span></td>
                        <td>
                            <a class="btn btn-small" href="<%= ctx %>/account/ordine?id=<%= o.getIdOrdine() %>">Dettagli</a>
                            <a class="btn btn-small" href="<%= ctx %>/account/fattura?id=<%= o.getIdOrdine() %>">Fattura</a>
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
