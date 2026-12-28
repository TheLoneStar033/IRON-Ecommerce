<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="it.unisa.iron.model.Ordine, it.unisa.iron.model.DettaglioOrdine, it.unisa.iron.model.Spedizione,
                 it.unisa.iron.model.Pagamento, it.unisa.iron.model.MetodoPagamento, it.unisa.iron.model.Utente,
                 it.unisa.iron.control.SessionKeys, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    Ordine o = (Ordine) request.getAttribute("ordine");
    Spedizione s = o.getSpedizione();
    Pagamento pag = o.getPagamento();
    String ctx = request.getContextPath();
    Utente chiGuarda = (Utente) session.getAttribute(SessionKeys.UTENTE);
    // an admin opening someone else's order sees the customer and goes back to the admin list
    boolean vistaAdmin = chiGuarda != null && chiGuarda.isAdmin() && chiGuarda.getIdUtente() != o.getIdUtente();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Ordine #<%= o.getIdOrdine() %> &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container">
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <div class="section-head">
        <div>
            <h1>Ordine #<%= o.getIdOrdine() %></h1>
            <p class="small">Effettuato il <%= FormatUtil.dataOra(o.getDataOrdine()) %> &middot;
                <span class="status status-<%= o.getStato().name().toLowerCase() %>"><%= FormatUtil.stato(o.getStato()) %></span></p>
            <% if (vistaAdmin) { %>
                <p class="small">Cliente: <strong><%= HtmlUtil.escape(o.getClienteNome()) %> <%= HtmlUtil.escape(o.getClienteCognome()) %></strong>
                    &middot; <%= HtmlUtil.escape(o.getClienteEmail()) %>
                    &middot; <a href="<%= ctx %>/admin/ordini?f_utente=<%= o.getIdUtente() %>">altri ordini del cliente</a></p>
            <% } %>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="<%= ctx %>/account/fattura?id=<%= o.getIdOrdine() %>">Visualizza fattura</a>
            <% if (vistaAdmin) { %>
                <a class="btn" href="<%= ctx %>/admin/ordini">&larr; Gestione ordini</a>
            <% } else { %>
                <a class="btn" href="<%= ctx %>/account/ordini">Tutti gli ordini</a>
            <% } %>
        </div>
    </div>

    <div class="table-wrap">
        <table class="table">
            <thead><tr><th>Prodotto</th><th>Prezzo unitario</th><th>Quantità</th><th>Totale</th></tr></thead>
            <tbody>
            <% for (DettaglioOrdine d : o.getDettagli()) { %>
                <tr>
                    <%-- name and price are the ones saved when the order was placed --%>
                    <td><%= HtmlUtil.escape(d.getNomeProdotto()) %></td>
                    <td><%= FormatUtil.euro(d.getPrezzoIvatoUnitario()) %></td>
                    <td><%= d.getQuantita() %></td>
                    <td><%= FormatUtil.euro(d.getTotale()) %></td>
                </tr>
            <% } %>
            </tbody>
            <tfoot>
                <tr><td colspan="3">Subtotale</td><td><%= FormatUtil.euro(o.getSubtotale()) %></td></tr>
                <tr><td colspan="3">Spedizione <%= s == null ? "" : s.getTipo().getEtichetta() %></td>
                    <td><%= s == null ? "" : (s.getSpese().signum() == 0 ? "Gratis" : FormatUtil.euro(s.getSpese())) %></td></tr>
                <tr class="row-total"><td colspan="3">Totale (IVA inclusa)</td><td><strong><%= FormatUtil.euro(o.getTotale()) %></strong></td></tr>
            </tfoot>
        </table>
    </div>

    <div class="grid-2 order-info">
        <section class="panel">
            <h2>Spedizione</h2>
            <p><strong><%= HtmlUtil.escape(o.getSpedNome()) %> <%= HtmlUtil.escape(o.getSpedCognome()) %></strong><br>
               <%= HtmlUtil.escape(o.getSpedVia()) %> <%= HtmlUtil.escape(o.getSpedCivico()) %><br>
               <%= HtmlUtil.escape(o.getSpedCap()) %> <%= HtmlUtil.escape(o.getSpedCitta()) %> (<%= HtmlUtil.escape(o.getSpedProvincia()) %>)<br>
               Tel. <%= HtmlUtil.escape(o.getSpedCellulare()) %></p>
            <% if (s != null && s.getConsegnaStimata() != null && o.getStato() != Ordine.Stato.ANNULLATO) { %>
                <p>Consegna prevista: <strong><%= FormatUtil.dataEstesa(s.getConsegnaStimata()) %></strong></p>
            <% } %>
        </section>
        <section class="panel">
            <h2>Pagamento</h2>
            <% if (pag != null) { %>
                <p><%= HtmlUtil.escape(pag.getRiferimento()) %><br>
                   <span class="small">Importo <%= FormatUtil.euro(pag.getImporto()) %> &middot; <%= FormatUtil.dataOra(pag.getDataPagamento()) %></span></p>
                <% if (pag.getMetodo() == MetodoPagamento.Tipo.BONIFICO) { %>
                    <p class="small">Esegui il bonifico a: IRON (dati di esempio) &middot; IBAN IT00 X000 0000 0000 0000 0000 000 &middot;
                       causale <strong><%= HtmlUtil.escape(o.getNumeroFattura()) %></strong></p>
                <% } %>
            <% } %>
        </section>
    </div>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
