<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, java.util.Map, java.math.BigDecimal, java.time.LocalDate,
                 it.unisa.iron.model.Carrello, it.unisa.iron.model.Carrello.CarrelloItem,
                 it.unisa.iron.model.Indirizzo, it.unisa.iron.model.MetodoPagamento, it.unisa.iron.model.Spedizione,
                 it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%!
    private static String v(Map<String, String> m, String k) { return HtmlUtil.escape(m.get(k)); }
    private static String err(Map<String, String> m, String k) { return HtmlUtil.escape(m.get(k)); }
    private static String inv(Map<String, String> m, String k) { return m.containsKey(k) ? " class=\"invalid\" aria-invalid=\"true\"" : ""; }
    private static String chk(boolean b) { return b ? " checked" : ""; }
%>
<%
    Carrello carrello = (Carrello) request.getAttribute("carrello");
    @SuppressWarnings("unchecked") List<Indirizzo> indirizzi = (List<Indirizzo>) request.getAttribute("indirizzi");
    @SuppressWarnings("unchecked") List<MetodoPagamento> metodi = (List<MetodoPagamento>) request.getAttribute("metodi");
    @SuppressWarnings("unchecked") Map<String, String> valori = (Map<String, String>) request.getAttribute("valori");
    @SuppressWarnings("unchecked") Map<String, String> errori = (Map<String, String>) request.getAttribute("errori");
    String token = (String) request.getAttribute("token");
    String ctx = request.getContextPath();

    BigDecimal subtotale = carrello.getTotale();
    String sceltaInd = valori.get("indirizzo");
    String sceltaMet = valori.get("metodo");
    String sceltaSped = valori.get("spedizione");
    String pagTipo = valori.get("pag_tipo") == null ? "CARTA" : valori.get("pag_tipo");
    LocalDate oggi = LocalDate.now();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Checkout &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
    <script src="<%= ctx %>/js/checkout.js" defer></script>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>

<main class="container">
    <h1>Completa l'ordine</h1>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <form action="<%= ctx %>/account/checkout" method="post" class="checkout" id="form-checkout" novalidate>
        <input type="hidden" name="token" value="<%= HtmlUtil.escape(token) %>">

        <div class="checkout-main">
            <%-- ============ 1. Address ============ --%>
            <fieldset class="panel">
                <legend>1. Indirizzo di spedizione</legend>
                <p class="field-error" id="err-indirizzo"><%= err(errori, "indirizzo") %></p>

                <% for (Indirizzo i : indirizzi) {
                       String id = String.valueOf(i.getIdIndirizzo()); %>
                    <label class="choice">
                        <input type="radio" name="indirizzo" value="<%= id %>" class="js-toggle" data-target="nuovo-indirizzo"<%= chk(id.equals(sceltaInd)) %>>
                        <span>
                            <strong><%= HtmlUtil.escape(i.getNome()) %> <%= HtmlUtil.escape(i.getCognome()) %></strong><br>
                            <%= HtmlUtil.escape(i.getVia()) %> <%= HtmlUtil.escape(i.getNumeroCivico()) %>,
                            <%= HtmlUtil.escape(i.getCap()) %> <%= HtmlUtil.escape(i.getCitta()) %> (<%= HtmlUtil.escape(i.getProvincia()) %>)
                        </span>
                    </label>
                <% } %>
                <label class="choice">
                    <input type="radio" name="indirizzo" value="nuovo" class="js-toggle" data-target="nuovo-indirizzo"<%= chk("nuovo".equals(sceltaInd)) %>>
                    <span><strong>Nuovo indirizzo</strong></span>
                </label>

                <div id="nuovo-indirizzo" class="subform" data-show-when="nuovo">
                    <div class="grid-2">
                        <div><label for="ind_nome">Nome</label>
                            <input id="ind_nome" name="ind_nome" maxlength="80" autocomplete="given-name" value="<%= v(valori, "ind_nome") %>"<%= inv(errori, "ind_nome") %>>
                            <p class="field-error"><%= err(errori, "ind_nome") %></p></div>
                        <div><label for="ind_cognome">Cognome</label>
                            <input id="ind_cognome" name="ind_cognome" maxlength="80" autocomplete="family-name" value="<%= v(valori, "ind_cognome") %>"<%= inv(errori, "ind_cognome") %>>
                            <p class="field-error"><%= err(errori, "ind_cognome") %></p></div>
                    </div>
                    <div class="grid-via">
                        <div><label for="ind_via">Via / Piazza</label>
                            <input id="ind_via" name="ind_via" maxlength="150" autocomplete="address-line1" value="<%= v(valori, "ind_via") %>"<%= inv(errori, "ind_via") %>>
                            <p class="field-error"><%= err(errori, "ind_via") %></p></div>
                        <div><label for="ind_civico">Civico</label>
                            <input id="ind_civico" name="ind_civico" maxlength="10" value="<%= v(valori, "ind_civico") %>"<%= inv(errori, "ind_civico") %>>
                            <p class="field-error"><%= err(errori, "ind_civico") %></p></div>
                    </div>
                    <div class="grid-3">
                        <div><label for="ind_cap">CAP</label>
                            <input id="ind_cap" name="ind_cap" maxlength="5" inputmode="numeric" autocomplete="postal-code" value="<%= v(valori, "ind_cap") %>"<%= inv(errori, "ind_cap") %>>
                            <p class="field-error"><%= err(errori, "ind_cap") %></p></div>
                        <div><label for="ind_citta">Città</label>
                            <input id="ind_citta" name="ind_citta" maxlength="100" autocomplete="address-level2" value="<%= v(valori, "ind_citta") %>"<%= inv(errori, "ind_citta") %>>
                            <p class="field-error"><%= err(errori, "ind_citta") %></p></div>
                        <div><label for="ind_provincia">Provincia</label>
                            <input id="ind_provincia" name="ind_provincia" maxlength="2" placeholder="SA" value="<%= v(valori, "ind_provincia") %>"<%= inv(errori, "ind_provincia") %>>
                            <p class="field-error"><%= err(errori, "ind_provincia") %></p></div>
                    </div>
                    <label for="ind_cellulare">Cellulare</label>
                    <input id="ind_cellulare" name="ind_cellulare" maxlength="20" inputmode="tel" autocomplete="tel" value="<%= v(valori, "ind_cellulare") %>"<%= inv(errori, "ind_cellulare") %>>
                    <p class="field-error"><%= err(errori, "ind_cellulare") %></p>
                    <label class="checkbox"><input type="checkbox" name="salva_indirizzo" value="1"<%= chk(!"".equals(valori.get("salva_indirizzo"))) %>> Salva questo indirizzo per i prossimi acquisti</label>
                </div>
            </fieldset>

            <%-- ============ 2. Shipping ============ --%>
            <fieldset class="panel">
                <legend>2. Spedizione</legend>
                <p class="field-error"><%= err(errori, "spedizione") %></p>
                <% for (Spedizione.Tipo t : Spedizione.Tipo.values()) {
                       BigDecimal spese = Spedizione.calcolaSpese(t, subtotale); %>
                    <label class="choice">
                        <input type="radio" name="spedizione" value="<%= t.name() %>" class="js-spedizione"
                               data-spese="<%= spese.toPlainString() %>" data-spese-label="<%= spese.signum() == 0 ? "Gratis" : FormatUtil.euro(spese) %>"<%= chk(t.name().equals(sceltaSped)) %>>
                        <span>
                            <strong><%= t.getEtichetta() %></strong> &middot; <%= spese.signum() == 0 ? "Gratis" : FormatUtil.euro(spese) %><br>
                            <span class="small">Consegna prevista <%= FormatUtil.dataEstesa(Spedizione.stimaConsegna(t, oggi)) %></span>
                        </span>
                    </label>
                <% } %>
                <% if (subtotale.compareTo(Spedizione.SOGLIA_GRATUITA) < 0) { %>
                    <p class="small">Spedizione standard gratuita per ordini da <%= FormatUtil.euro(Spedizione.SOGLIA_GRATUITA) %>.</p>
                <% } %>
            </fieldset>

            <%-- ============ 3. Payment ============ --%>
            <fieldset class="panel">
                <legend>3. Pagamento</legend>
                <p class="field-error"><%= err(errori, "metodo") %></p>
                <% for (MetodoPagamento m : metodi) {
                       String id = String.valueOf(m.getIdMetodo()); %>
                    <label class="choice">
                        <input type="radio" name="metodo" value="<%= id %>" class="js-toggle" data-target="nuovo-metodo"<%= chk(id.equals(sceltaMet)) %>>
                        <span><strong><%= HtmlUtil.escape(m.getDescrizione()) %></strong>
                            <% if (m.getScadenza() != null) { %><span class="small"> &middot; scad. <%= HtmlUtil.escape(m.getScadenza()) %></span><% } %></span>
                    </label>
                <% } %>
                <label class="choice">
                    <input type="radio" name="metodo" value="nuovo" class="js-toggle" data-target="nuovo-metodo"<%= chk("nuovo".equals(sceltaMet)) %>>
                    <span><strong>Nuovo metodo di pagamento</strong></span>
                </label>

                <div id="nuovo-metodo" class="subform" data-show-when="nuovo">
                    <p class="field-error"><%= err(errori, "pag_tipo") %></p>
                    <div class="tabs" role="radiogroup" aria-label="Tipo di pagamento">
                        <label class="tab"><input type="radio" name="pag_tipo" value="CARTA" class="js-pagtipo"<%= chk("CARTA".equals(pagTipo)) %>> Carta</label>
                        <label class="tab"><input type="radio" name="pag_tipo" value="PAYPAL" class="js-pagtipo"<%= chk("PAYPAL".equals(pagTipo)) %>> PayPal</label>
                        <label class="tab"><input type="radio" name="pag_tipo" value="BONIFICO" class="js-pagtipo"<%= chk("BONIFICO".equals(pagTipo)) %>> Bonifico</label>
                    </div>

                    <div class="pag-box" data-pag="CARTA">
                        <label for="carta_titolare">Titolare della carta</label>
                        <input id="carta_titolare" name="carta_titolare" maxlength="160" autocomplete="cc-name" value="<%= v(valori, "carta_titolare") %>"<%= inv(errori, "carta_titolare") %>>
                        <p class="field-error"><%= err(errori, "carta_titolare") %></p>
                        <label for="carta_numero">Numero della carta</label>
                        <%-- the card number is never sent back to the page --%>
                        <input id="carta_numero" name="carta_numero" maxlength="23" inputmode="numeric" autocomplete="cc-number"<%= inv(errori, "carta_numero") %>>
                        <p class="field-error"><%= err(errori, "carta_numero") %></p>
                        <div class="grid-2">
                            <div><label for="carta_scadenza">Scadenza (MM/AAAA)</label>
                                <input id="carta_scadenza" name="carta_scadenza" maxlength="7" placeholder="MM/AAAA" autocomplete="cc-exp" value="<%= v(valori, "carta_scadenza") %>"<%= inv(errori, "carta_scadenza") %>>
                                <p class="field-error"><%= err(errori, "carta_scadenza") %></p></div>
                            <div><label for="carta_cvv">CVV</label>
                                <input id="carta_cvv" name="carta_cvv" maxlength="4" inputmode="numeric" autocomplete="cc-csc"<%= inv(errori, "carta_cvv") %>>
                                <p class="field-error"><%= err(errori, "carta_cvv") %></p></div>
                        </div>
                    </div>
                    <div class="pag-box" data-pag="PAYPAL">
                        <label for="paypal_email">Email del conto PayPal</label>
                        <input id="paypal_email" name="paypal_email" type="email" maxlength="255" value="<%= v(valori, "paypal_email") %>"<%= inv(errori, "paypal_email") %>>
                        <p class="field-error"><%= err(errori, "paypal_email") %></p>
                    </div>
                    <div class="pag-box" data-pag="BONIFICO">
                        <p class="small">Riceverai le coordinate bancarie nella pagina dell'ordine. La merce parte all'accredito del bonifico.</p>
                    </div>
                    <label class="checkbox"><input type="checkbox" name="salva_metodo" value="1"<%= chk(!"".equals(valori.get("salva_metodo"))) %>> Salva questo metodo (solo carta o PayPal; della carta conserviamo solo le ultime 4 cifre)</label>
                </div>
                <p class="small">Pagamento simulato a scopo didattico: nessun addebito reale.</p>
            </fieldset>
        </div>

        <%-- ============ Summary ============ --%>
        <aside class="panel checkout-summary">
            <h2>Riepilogo</h2>
            <ul class="summary-lines">
                <% for (CarrelloItem item : carrello.getItems()) { %>
                    <li><span><%= item.getQuantita() %> &times; <%= HtmlUtil.escape(item.getProdotto().getNome()) %></span>
                        <span><%= FormatUtil.euro(item.getTotale()) %></span></li>
                <% } %>
            </ul>
            <p class="summary-row"><span>Subtotale</span><span><%= FormatUtil.euro(subtotale) %></span></p>
            <p class="summary-row"><span>Spedizione</span><span id="summary-spese">&mdash;</span></p>
            <p class="summary-row summary-total"><span>Totale</span><strong id="summary-totale" data-subtotale="<%= subtotale.toPlainString() %>"><%= FormatUtil.euro(subtotale) %></strong></p>
            <p class="small">IVA inclusa (<%= FormatUtil.euro(carrello.getTotaleIva()) %>)</p>
            <button type="submit" class="btn btn-primary btn-block" id="btn-conferma">Conferma e paga</button>
            <a class="small" href="<%= ctx %>/carrello">&larr; Modifica il carrello</a>
        </aside>
    </form>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
