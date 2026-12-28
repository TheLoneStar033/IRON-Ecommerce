<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, java.math.BigDecimal, it.unisa.iron.model.Ordine, it.unisa.iron.model.Utente,
                 it.unisa.iron.control.admin.OrdiniAdminServlet.Filtri,
                 it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    @SuppressWarnings("unchecked")
    List<Ordine> ordini = (List<Ordine>) request.getAttribute("ordini");
    String ctx = request.getContextPath();
    if (ordini == null) {                       // JSP opened directly: go through the servlet
        response.sendRedirect(ctx + "/admin/ordini");
        return;
    }
    Filtri f = (Filtri) request.getAttribute("filtri");
    BigDecimal incasso = (BigDecimal) request.getAttribute("incasso");
    Utente clienteSel = (Utente) request.getAttribute("clienteSelezionato");
%>
<%!
    /** Hidden inputs that repeat the current filters, so a POST comes back to the same list. */
    private static String filtriNascosti(Filtri f) {
        StringBuilder sb = new StringBuilder();
        if (f.da != null) sb.append("<input type=\"hidden\" name=\"f_da\" value=\"").append(f.da).append("\">");
        if (f.a != null) sb.append("<input type=\"hidden\" name=\"f_a\" value=\"").append(f.a).append("\">");
        if (f.idUtente != null) sb.append("<input type=\"hidden\" name=\"f_utente\" value=\"").append(f.idUtente).append("\">");
        if (!f.cliente.isEmpty()) sb.append("<input type=\"hidden\" name=\"f_cliente\" value=\"").append(HtmlUtil.escape(f.cliente)).append("\">");
        if (f.stato != null) sb.append("<input type=\"hidden\" name=\"f_stato\" value=\"").append(f.stato.name()).append("\">");
        return sb.toString();
    }
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Gestione ordini &middot; IRON Admin</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>

<main class="container">
    <jsp:include page="/WEB-INF/fragments/admin-nav.jsp"><jsp:param name="sezione" value="ordini"/></jsp:include>
    <h1>Gestione ordini</h1>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <%-- ============ Filters (GET: the URL can be bookmarked) ============ --%>
    <form action="<%= ctx %>/admin/ordini" method="get" class="panel filters">
        <div>
            <label for="f_da">Dal</label>
            <input type="date" id="f_da" name="f_da" value="<%= f.da == null ? "" : f.da %>">
        </div>
        <div>
            <label for="f_a">Al</label>
            <input type="date" id="f_a" name="f_a" value="<%= f.a == null ? "" : f.a %>">
        </div>
        <div class="filter-wide">
            <label for="f_cliente">Cliente</label>
            <input type="search" id="f_cliente" name="f_cliente" maxlength="100" placeholder="Nome, cognome, email o username"
                   value="<%= HtmlUtil.escape(f.cliente) %>">
        </div>
        <div>
            <label for="f_stato">Stato</label>
            <select id="f_stato" name="f_stato">
                <option value="">Tutti</option>
                <% for (Ordine.Stato s : Ordine.Stato.values()) { %>
                    <option value="<%= s.name() %>"<%= s == f.stato ? " selected" : "" %>><%= FormatUtil.stato(s) %></option>
                <% } %>
            </select>
        </div>
        <% if (f.idUtente != null) { %>
            <input type="hidden" name="f_utente" value="<%= f.idUtente %>">
        <% } %>
        <div class="filter-actions">
            <button type="submit" class="btn btn-primary">Filtra</button>
            <% if (f.isAttivo()) { %><a class="btn" href="<%= ctx %>/admin/ordini">Azzera filtri</a><% } %>
        </div>
    </form>

    <% if (f.idUtente != null) { %>
        <p class="chip">
            Ordini del cliente:
            <strong><%= clienteSel == null ? "#" + f.idUtente : HtmlUtil.escape(clienteSel.getNome() + " " + clienteSel.getCognome() + " (" + clienteSel.getEmail() + ")") %></strong>
            <a href="<%= ctx %>/admin/ordini" aria-label="Rimuovi il filtro cliente">&times;</a>
        </p>
    <% } %>

    <p class="results-summary">
        <strong><%= ordini.size() %></strong> <%= ordini.size() == 1 ? "ordine" : "ordini" %>
        &middot; incasso <strong><%= FormatUtil.euro(incasso) %></strong>
        <span class="small">(ordini annullati esclusi)</span>
    </p>

    <% if (ordini.isEmpty()) { %>
        <p class="empty">Nessun ordine corrisponde ai filtri.</p>
    <% } else { %>
    <div class="table-wrap">
        <table class="table orders-table admin-orders">
            <thead>
                <tr><th>Ordine</th><th>Data</th><th>Cliente</th><th>Articoli</th><th>Totale</th><th>Stato</th><th>Azioni</th></tr>
            </thead>
            <tbody>
            <% for (Ordine o : ordini) { %>
                <tr>
                    <td data-label="Ordine"><a href="<%= ctx %>/account/ordine?id=<%= o.getIdOrdine() %>">#<%= o.getIdOrdine() %></a></td>
                    <td data-label="Data"><%= FormatUtil.dataOra(o.getDataOrdine()) %></td>
                    <td data-label="Cliente">
                        <a href="<%= ctx %>/admin/ordini?f_utente=<%= o.getIdUtente() %>" title="Tutti gli ordini di questo cliente">
                            <%= HtmlUtil.escape(o.getClienteNome()) %> <%= HtmlUtil.escape(o.getClienteCognome()) %></a><br>
                        <span class="small"><%= HtmlUtil.escape(o.getClienteEmail()) %></span>
                    </td>
                    <td data-label="Articoli"><%= o.getNumeroArticoli() %></td>
                    <td data-label="Totale"><strong><%= FormatUtil.euro(o.getTotale()) %></strong></td>
                    <td data-label="Stato"><span class="status status-<%= o.getStato().name().toLowerCase() %>"><%= FormatUtil.stato(o.getStato()) %></span></td>
                    <td class="order-actions">
                        <a class="btn btn-small" href="<%= ctx %>/account/ordine?id=<%= o.getIdOrdine() %>">Dettagli</a>
                        <a class="btn btn-small" href="<%= ctx %>/account/fattura?id=<%= o.getIdOrdine() %>">Fattura</a>

                        <% if (o.getStato() == Ordine.Stato.IN_ELABORAZIONE) { %>
                            <form action="<%= ctx %>/admin/ordini" method="post" class="inline-form">
                                <input type="hidden" name="action" value="stato">
                                <input type="hidden" name="id" value="<%= o.getIdOrdine() %>">
                                <input type="hidden" name="statoAttuale" value="IN_ELABORAZIONE">
                                <input type="hidden" name="nuovo" value="SPEDITO">
                                <%= filtriNascosti(f) %>
                                <button type="submit" class="btn btn-small btn-primary">Segna spedito</button>
                            </form>
                            <%-- cancelling restocks the products: inline confirmation, no confirm() --%>
                            <div class="confirm-delete">
                                <button type="button" class="btn btn-small js-confirm-open">Annulla ordine</button>
                                <form action="<%= ctx %>/admin/ordini" method="post" class="confirm-box" hidden>
                                    <input type="hidden" name="action" value="stato">
                                    <input type="hidden" name="id" value="<%= o.getIdOrdine() %>">
                                    <input type="hidden" name="statoAttuale" value="IN_ELABORAZIONE">
                                    <input type="hidden" name="nuovo" value="ANNULLATO">
                                    <%= filtriNascosti(f) %>
                                    <span>Annullare l'ordine #<%= o.getIdOrdine() %>? I prodotti torneranno in magazzino.</span>
                                    <button type="submit" class="btn btn-small btn-danger">Conferma annullamento</button>
                                    <button type="button" class="btn btn-small js-confirm-cancel">Indietro</button>
                                </form>
                            </div>
                        <% } else if (o.getStato() == Ordine.Stato.SPEDITO) { %>
                            <form action="<%= ctx %>/admin/ordini" method="post" class="inline-form">
                                <input type="hidden" name="action" value="stato">
                                <input type="hidden" name="id" value="<%= o.getIdOrdine() %>">
                                <input type="hidden" name="statoAttuale" value="SPEDITO">
                                <input type="hidden" name="nuovo" value="CONSEGNATO">
                                <%= filtriNascosti(f) %>
                                <button type="submit" class="btn btn-small btn-primary">Segna consegnato</button>
                            </form>
                        <% } %>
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
