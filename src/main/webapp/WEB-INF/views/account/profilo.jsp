<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.List, java.util.Map, it.unisa.iron.model.Indirizzo, it.unisa.iron.model.MetodoPagamento,
                 it.unisa.iron.model.util.HtmlUtil" %>
<%!
    private static String v(Map<String, String> m, String k) { return HtmlUtil.escape(m.get(k)); }
    private static String err(Map<String, String> m, String k) { return HtmlUtil.escape(m.get(k)); }
    private static String inv(Map<String, String> m, String k) { return m.containsKey(k) ? " class=\"invalid\" aria-invalid=\"true\"" : ""; }
    private static String chk(boolean b) { return b ? " checked" : ""; }
%>
<%
    @SuppressWarnings("unchecked") List<Indirizzo> indirizzi = (List<Indirizzo>) request.getAttribute("indirizzi");
    @SuppressWarnings("unchecked") List<MetodoPagamento> metodi = (List<MetodoPagamento>) request.getAttribute("metodi");
    @SuppressWarnings("unchecked") Map<String, String> valori = (Map<String, String>) request.getAttribute("valori");
    @SuppressWarnings("unchecked") Map<String, String> errori = (Map<String, String>) request.getAttribute("errori");
    String ctx = request.getContextPath();
    boolean modificaIndirizzo = valori.get("id_indirizzo") != null && !valori.get("id_indirizzo").isEmpty();
    String pagTipo = valori.get("pag_tipo") == null ? "CARTA" : valori.get("pag_tipo");
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Il mio profilo &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container">
    <div class="section-head">
        <h1>Il mio profilo</h1>
        <a class="btn" href="<%= ctx %>/account/ordini">I miei ordini</a>
    </div>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <nav class="profile-tabs" aria-label="Sezioni del profilo">
        <a href="#dati">Dati personali</a> <a href="#password">Password</a>
        <a href="#indirizzi">Indirizzi</a> <a href="#pagamenti">Metodi di pagamento</a>
    </nav>

    <div class="profile-grid">
        <%-- ============ Personal data ============ --%>
        <section class="panel" id="dati">
            <h2>Dati personali</h2>
            <form action="<%= ctx %>/account/profilo" method="post" class="form" novalidate>
                <input type="hidden" name="action" value="dati">
                <div class="grid-2">
                    <div><label for="nome">Nome</label>
                        <input id="nome" name="nome" maxlength="80" autocomplete="given-name" value="<%= v(valori, "nome") %>"<%= inv(errori, "nome") %>>
                        <p class="field-error"><%= err(errori, "nome") %></p></div>
                    <div><label for="cognome">Cognome</label>
                        <input id="cognome" name="cognome" maxlength="80" autocomplete="family-name" value="<%= v(valori, "cognome") %>"<%= inv(errori, "cognome") %>>
                        <p class="field-error"><%= err(errori, "cognome") %></p></div>
                </div>
                <label for="username">Username</label>
                <input id="username" name="username" maxlength="50" autocomplete="username" value="<%= v(valori, "username") %>"<%= inv(errori, "username") %>>
                <p class="field-error"><%= err(errori, "username") %></p>
                <label for="email">Email</label>
                <input id="email" name="email" type="email" maxlength="255" autocomplete="email" value="<%= v(valori, "email") %>"<%= inv(errori, "email") %>>
                <p class="field-error"><%= err(errori, "email") %></p>
                <button type="submit" class="btn btn-primary">Salva dati</button>
            </form>
        </section>

        <%-- ============ Password ============ --%>
        <section class="panel" id="password">
            <h2>Cambia password</h2>
            <form action="<%= ctx %>/account/profilo" method="post" class="form" novalidate>
                <input type="hidden" name="action" value="password">
                <%-- passwords are never sent back to the page --%>
                <label for="password_attuale">Password attuale</label>
                <input id="password_attuale" name="password_attuale" type="password" autocomplete="current-password"<%= inv(errori, "password_attuale") %>>
                <p class="field-error"><%= err(errori, "password_attuale") %></p>
                <label for="password_nuova">Nuova password</label>
                <input id="password_nuova" name="password_nuova" type="password" maxlength="128" autocomplete="new-password"<%= inv(errori, "password_nuova") %>>
                <p class="field-error"><%= err(errori, "password_nuova") %></p>
                <label for="password_conferma">Conferma nuova password</label>
                <input id="password_conferma" name="password_conferma" type="password" maxlength="128" autocomplete="new-password"<%= inv(errori, "password_conferma") %>>
                <p class="field-error"><%= err(errori, "password_conferma") %></p>
                <p class="small">Almeno 8 caratteri, con almeno una lettera e un numero.</p>
                <button type="submit" class="btn btn-primary">Cambia password</button>
            </form>
        </section>
    </div>

    <%-- ============ Addresses ============ --%>
    <section class="panel" id="indirizzi">
        <h2>Indirizzi di spedizione</h2>
        <% if (indirizzi.isEmpty()) { %>
            <p class="empty">Nessun indirizzo salvato.</p>
        <% } else { %>
            <ul class="saved-list">
            <% for (Indirizzo i : indirizzi) { %>
                <li>
                    <div>
                        <strong><%= HtmlUtil.escape(i.getNome()) %> <%= HtmlUtil.escape(i.getCognome()) %></strong>
                        <% if (i.isPredefinito()) { %><span class="status status-consegnato">Predefinito</span><% } %><br>
                        <%= HtmlUtil.escape(i.getVia()) %> <%= HtmlUtil.escape(i.getNumeroCivico()) %>,
                        <%= HtmlUtil.escape(i.getCap()) %> <%= HtmlUtil.escape(i.getCitta()) %> (<%= HtmlUtil.escape(i.getProvincia()) %>)
                        &middot; Tel. <%= HtmlUtil.escape(i.getCellulare()) %>
                    </div>
                    <div class="order-actions">
                        <a class="btn btn-small" href="<%= ctx %>/account/profilo?indirizzo=<%= i.getIdIndirizzo() %>#indirizzi">Modifica</a>
                        <% if (!i.isPredefinito()) { %>
                            <form action="<%= ctx %>/account/profilo" method="post" class="inline-form">
                                <input type="hidden" name="action" value="indirizzo_predefinito">
                                <input type="hidden" name="id_indirizzo" value="<%= i.getIdIndirizzo() %>">
                                <button type="submit" class="btn btn-small">Rendi predefinito</button>
                            </form>
                        <% } %>
                        <div class="confirm-delete">
                            <button type="button" class="btn btn-small js-confirm-open">Elimina</button>
                            <form action="<%= ctx %>/account/profilo" method="post" class="confirm-box" hidden>
                                <input type="hidden" name="action" value="indirizzo_elimina">
                                <input type="hidden" name="id_indirizzo" value="<%= i.getIdIndirizzo() %>">
                                <span>Eliminare questo indirizzo? Gli ordini già fatti non cambiano.</span>
                                <button type="submit" class="btn btn-small btn-danger">Elimina</button>
                                <button type="button" class="btn btn-small js-confirm-cancel">Annulla</button>
                            </form>
                        </div>
                    </div>
                </li>
            <% } %>
            </ul>
        <% } %>

        <h3><%= modificaIndirizzo ? "Modifica indirizzo" : "Aggiungi un indirizzo" %></h3>
        <form action="<%= ctx %>/account/profilo" method="post" class="form" novalidate>
            <input type="hidden" name="action" value="indirizzo_salva">
            <input type="hidden" name="id_indirizzo" value="<%= v(valori, "id_indirizzo") %>">
            <div class="subform-plain">
                <div class="grid-2">
                    <div><label for="ind_nome">Nome</label>
                        <input id="ind_nome" name="ind_nome" maxlength="80" value="<%= v(valori, "ind_nome") %>"<%= inv(errori, "ind_nome") %>>
                        <p class="field-error"><%= err(errori, "ind_nome") %></p></div>
                    <div><label for="ind_cognome">Cognome</label>
                        <input id="ind_cognome" name="ind_cognome" maxlength="80" value="<%= v(valori, "ind_cognome") %>"<%= inv(errori, "ind_cognome") %>>
                        <p class="field-error"><%= err(errori, "ind_cognome") %></p></div>
                </div>
                <div class="grid-via">
                    <div><label for="ind_via">Via / Piazza</label>
                        <input id="ind_via" name="ind_via" maxlength="150" value="<%= v(valori, "ind_via") %>"<%= inv(errori, "ind_via") %>>
                        <p class="field-error"><%= err(errori, "ind_via") %></p></div>
                    <div><label for="ind_civico">Civico</label>
                        <input id="ind_civico" name="ind_civico" maxlength="10" value="<%= v(valori, "ind_civico") %>"<%= inv(errori, "ind_civico") %>>
                        <p class="field-error"><%= err(errori, "ind_civico") %></p></div>
                </div>
                <div class="grid-3">
                    <div><label for="ind_cap">CAP</label>
                        <input id="ind_cap" name="ind_cap" maxlength="5" inputmode="numeric" value="<%= v(valori, "ind_cap") %>"<%= inv(errori, "ind_cap") %>>
                        <p class="field-error"><%= err(errori, "ind_cap") %></p></div>
                    <div><label for="ind_citta">Città</label>
                        <input id="ind_citta" name="ind_citta" maxlength="100" value="<%= v(valori, "ind_citta") %>"<%= inv(errori, "ind_citta") %>>
                        <p class="field-error"><%= err(errori, "ind_citta") %></p></div>
                    <div><label for="ind_provincia">Provincia</label>
                        <input id="ind_provincia" name="ind_provincia" maxlength="2" placeholder="SA" value="<%= v(valori, "ind_provincia") %>"<%= inv(errori, "ind_provincia") %>>
                        <p class="field-error"><%= err(errori, "ind_provincia") %></p></div>
                </div>
                <label for="ind_cellulare">Cellulare</label>
                <input id="ind_cellulare" name="ind_cellulare" maxlength="20" inputmode="tel" value="<%= v(valori, "ind_cellulare") %>"<%= inv(errori, "ind_cellulare") %>>
                <p class="field-error"><%= err(errori, "ind_cellulare") %></p>
                <label class="checkbox"><input type="checkbox" name="predefinito" value="1"<%= chk("1".equals(valori.get("predefinito"))) %>> Usa come indirizzo predefinito</label>
                <div class="form-actions">
                    <button type="submit" class="btn btn-primary"><%= modificaIndirizzo ? "Salva modifiche" : "Aggiungi indirizzo" %></button>
                    <% if (modificaIndirizzo) { %><a class="btn" href="<%= ctx %>/account/profilo#indirizzi">Annulla</a><% } %>
                </div>
            </div>
        </form>
    </section>

    <%-- ============ Payment methods ============ --%>
    <section class="panel" id="pagamenti">
        <h2>Metodi di pagamento</h2>
        <% if (metodi.isEmpty()) { %>
            <p class="empty">Nessun metodo di pagamento salvato.</p>
        <% } else { %>
            <ul class="saved-list">
            <% for (MetodoPagamento m : metodi) { %>
                <li>
                    <div>
                        <strong><%= HtmlUtil.escape(m.getDescrizione()) %></strong>
                        <% if (m.isPredefinito()) { %><span class="status status-consegnato">Predefinito</span><% } %>
                        <% if (m.getScadenza() != null) { %><br><span class="small">Scadenza <%= HtmlUtil.escape(m.getScadenza()) %> &middot; <%= HtmlUtil.escape(m.getTitolare()) %></span><% } %>
                    </div>
                    <div class="order-actions">
                        <% if (!m.isPredefinito()) { %>
                            <form action="<%= ctx %>/account/profilo" method="post" class="inline-form">
                                <input type="hidden" name="action" value="metodo_predefinito">
                                <input type="hidden" name="id_metodo" value="<%= m.getIdMetodo() %>">
                                <button type="submit" class="btn btn-small">Rendi predefinito</button>
                            </form>
                        <% } %>
                        <div class="confirm-delete">
                            <button type="button" class="btn btn-small js-confirm-open">Elimina</button>
                            <form action="<%= ctx %>/account/profilo" method="post" class="confirm-box" hidden>
                                <input type="hidden" name="action" value="metodo_elimina">
                                <input type="hidden" name="id_metodo" value="<%= m.getIdMetodo() %>">
                                <span>Eliminare questo metodo di pagamento?</span>
                                <button type="submit" class="btn btn-small btn-danger">Elimina</button>
                                <button type="button" class="btn btn-small js-confirm-cancel">Annulla</button>
                            </form>
                        </div>
                    </div>
                </li>
            <% } %>
            </ul>
        <% } %>

        <h3>Aggiungi un metodo di pagamento</h3>
        <form action="<%= ctx %>/account/profilo" method="post" class="form js-pagform" novalidate>
            <input type="hidden" name="action" value="metodo_salva">
            <div class="subform-plain">
                <p class="field-error"><%= err(errori, "pag_tipo") %></p>
                <div class="tabs" role="radiogroup" aria-label="Tipo di pagamento">
                    <label class="tab"><input type="radio" name="pag_tipo" value="CARTA" class="js-pagtipo"<%= chk("CARTA".equals(pagTipo)) %>> Carta</label>
                    <label class="tab"><input type="radio" name="pag_tipo" value="PAYPAL" class="js-pagtipo"<%= chk("PAYPAL".equals(pagTipo)) %>> PayPal</label>
                </div>
                <div class="pag-box" data-pag="CARTA">
                    <label for="carta_titolare">Titolare della carta</label>
                    <input id="carta_titolare" name="carta_titolare" maxlength="160" autocomplete="cc-name" value="<%= v(valori, "carta_titolare") %>"<%= inv(errori, "carta_titolare") %>>
                    <p class="field-error"><%= err(errori, "carta_titolare") %></p>
                    <label for="carta_numero">Numero della carta</label>
                    <input id="carta_numero" name="carta_numero" maxlength="23" inputmode="numeric" autocomplete="cc-number"<%= inv(errori, "carta_numero") %>>
                    <p class="field-error"><%= err(errori, "carta_numero") %></p>
                    <div class="grid-2">
                        <div><label for="carta_scadenza">Scadenza (MM/AAAA)</label>
                            <input id="carta_scadenza" name="carta_scadenza" maxlength="7" placeholder="MM/AAAA" value="<%= v(valori, "carta_scadenza") %>"<%= inv(errori, "carta_scadenza") %>>
                            <p class="field-error"><%= err(errori, "carta_scadenza") %></p></div>
                        <div><label for="carta_cvv">CVV</label>
                            <input id="carta_cvv" name="carta_cvv" maxlength="4" inputmode="numeric" autocomplete="cc-csc"<%= inv(errori, "carta_cvv") %>>
                            <p class="field-error"><%= err(errori, "carta_cvv") %></p></div>
                    </div>
                    <p class="small">Il numero e il CVV servono solo per la verifica: conserviamo esclusivamente le ultime 4 cifre.</p>
                </div>
                <div class="pag-box" data-pag="PAYPAL">
                    <label for="paypal_email">Email del conto PayPal</label>
                    <input id="paypal_email" name="paypal_email" type="email" maxlength="255" value="<%= v(valori, "paypal_email") %>"<%= inv(errori, "paypal_email") %>>
                    <p class="field-error"><%= err(errori, "paypal_email") %></p>
                </div>
                <label class="checkbox"><input type="checkbox" name="predefinito_metodo" value="1"<%= chk("1".equals(valori.get("predefinito_metodo"))) %>> Usa come metodo predefinito</label>
                <div class="form-actions"><button type="submit" class="btn btn-primary">Aggiungi metodo</button></div>
            </div>
        </form>
    </section>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
