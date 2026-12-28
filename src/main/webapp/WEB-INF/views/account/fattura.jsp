<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.Map, java.math.BigDecimal, it.unisa.iron.model.Ordine, it.unisa.iron.model.DettaglioOrdine,
                 it.unisa.iron.model.Spedizione, it.unisa.iron.model.Pagamento,
                 it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    Ordine o = (Ordine) request.getAttribute("ordine");
    Spedizione s = o.getSpedizione();
    Pagamento pag = o.getPagamento();
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Fattura <%= HtmlUtil.escape(o.getNumeroFattura()) %> &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body class="invoice-page">
<jsp:include page="/WEB-INF/fragments/header.jsp"/>

<main class="container">
    <%-- screen-only toolbar: hidden by @media print --%>
    <div class="invoice-toolbar no-print">
        <a class="btn" href="<%= ctx %>/account/ordine?id=<%= o.getIdOrdine() %>">&larr; Torna all'ordine</a>
        <button type="button" class="btn btn-primary js-print">Stampa / Salva PDF</button>
    </div>

    <article class="invoice">
        <header class="invoice-head">
            <div>
                <p class="invoice-brand">IRON</p>
                <p class="small">Hardware, componenti PC ed elettronica<br>
                    Dati del venditore di esempio (progetto didattico)<br>
                    Via Esempio 1, 00000 Città (XX) &middot; P.IVA 00000000000</p>
            </div>
            <div class="invoice-meta">
                <h1>Fattura</h1>
                <p>N. <strong><%= HtmlUtil.escape(o.getNumeroFattura()) %></strong><br>
                   Data <%= FormatUtil.data(o.getDataOrdine()) %><br>
                   Ordine #<%= o.getIdOrdine() %></p>
                <% if (o.getStato() == Ordine.Stato.ANNULLATO) { %>
                    <p class="invoice-void">ORDINE ANNULLATO</p>
                <% } %>
            </div>
        </header>

        <section class="invoice-parties">
            <div>
                <h2>Destinatario</h2>
                <p><%= HtmlUtil.escape(o.getSpedNome()) %> <%= HtmlUtil.escape(o.getSpedCognome()) %><br>
                   <%= HtmlUtil.escape(o.getSpedVia()) %> <%= HtmlUtil.escape(o.getSpedCivico()) %><br>
                   <%= HtmlUtil.escape(o.getSpedCap()) %> <%= HtmlUtil.escape(o.getSpedCitta()) %> (<%= HtmlUtil.escape(o.getSpedProvincia()) %>)</p>
            </div>
            <div>
                <h2>Pagamento</h2>
                <p><%= pag == null ? "" : HtmlUtil.escape(pag.getRiferimento()) %><br>
                   <%= pag == null ? "" : FormatUtil.dataOra(pag.getDataPagamento()) %></p>
            </div>
        </section>

        <table class="table invoice-lines">
            <thead>
                <tr><th>Descrizione</th><th class="num">Q.tà</th><th class="num">Prezzo netto</th><th class="num">IVA</th><th class="num">Imponibile</th></tr>
            </thead>
            <tbody>
            <% for (DettaglioOrdine d : o.getDettagli()) { %>
                <tr>
                    <td><%= HtmlUtil.escape(d.getNomeProdotto()) %></td>
                    <td class="num"><%= d.getQuantita() %></td>
                    <td class="num"><%= FormatUtil.euro(d.getPrezzoUnitario()) %></td>
                    <td class="num"><%= FormatUtil.percentuale(d.getIva()) %></td>
                    <td class="num"><%= FormatUtil.euro(d.getImponibile()) %></td>
                </tr>
            <% } %>
            </tbody>
        </table>

        <div class="invoice-totals">
            <table class="table">
                <thead><tr><th>Aliquota IVA</th><th class="num">Imponibile</th><th class="num">Imposta</th></tr></thead>
                <tbody>
                <% for (Map.Entry<BigDecimal, BigDecimal[]> e : o.getRiepilogoIva().entrySet()) { %>
                    <tr><td><%= FormatUtil.percentuale(e.getKey()) %></td>
                        <td class="num"><%= FormatUtil.euro(e.getValue()[0]) %></td>
                        <td class="num"><%= FormatUtil.euro(e.getValue()[1]) %></td></tr>
                <% } %>
                </tbody>
            </table>
            <dl class="invoice-sum">
                <dt>Totale imponibile</dt><dd><%= FormatUtil.euro(o.getTotaleImponibile()) %></dd>
                <dt>Totale IVA</dt><dd><%= FormatUtil.euro(o.getTotaleIva()) %></dd>
                <dt>Spedizione <%= s == null ? "" : s.getTipo().getEtichetta() %> (IVA incl.)</dt>
                <dd><%= s == null ? "" : FormatUtil.euro(s.getSpese()) %></dd>
                <dt class="invoice-grand">Totale documento</dt><dd class="invoice-grand"><%= FormatUtil.euro(o.getTotale()) %></dd>
            </dl>
        </div>

        <footer class="invoice-foot small">
            Documento generato da IRON per il progetto di Tecnologie Software per il Web. Non valido ai fini fiscali.
        </footer>
    </article>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
