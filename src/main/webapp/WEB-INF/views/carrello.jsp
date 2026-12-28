<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="it.unisa.iron.model.Carrello, it.unisa.iron.model.Carrello.CarrelloItem, it.unisa.iron.model.Prodotto,
                 it.unisa.iron.control.SessionKeys, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%
    Carrello carrello = (Carrello) request.getAttribute("carrello");
    boolean loggato = session.getAttribute(SessionKeys.UTENTE) != null;
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Carrello &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container">
    <h1>Il tuo carrello</h1>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>

    <% if (carrello.isVuoto()) { %>
        <p class="empty">Il carrello è vuoto.</p>
        <a class="btn btn-primary" href="<%= ctx %>/catalogo">Sfoglia il catalogo</a>
    <% } else { %>
        <div class="table-wrap">
            <table class="table cart-table">
                <thead>
                    <tr><th>Prodotto</th><th>Prezzo</th><th>Quantità</th><th>Totale</th><th><span class="visually-hidden">Azioni</span></th></tr>
                </thead>
                <tbody>
                <% for (CarrelloItem item : carrello.getItems()) {
                       Prodotto p = item.getProdotto();
                       int max = Math.min(p.getDisponibilita(), Carrello.MAX_QUANTITA); %>
                    <tr>
                        <td data-label="Prodotto">
                            <a href="<%= ctx %>/prodotto?id=<%= p.getIdProdotto() %>"><%= HtmlUtil.escape(p.getNome()) %></a>
                        </td>
                        <td data-label="Prezzo"><%= FormatUtil.euro(p.getPrezzoIvato()) %></td>
                        <td data-label="Quantità">
                            <form action="<%= ctx %>/carrello" method="post" class="qty-form">
                                <input type="hidden" name="action" value="aggiorna">
                                <input type="hidden" name="id" value="<%= p.getIdProdotto() %>">
                                <label class="visually-hidden" for="q<%= p.getIdProdotto() %>">Quantità di <%= HtmlUtil.escape(p.getNome()) %></label>
                                <input type="number" id="q<%= p.getIdProdotto() %>" name="quantita"
                                       value="<%= item.getQuantita() %>" min="0" max="<%= max %>" required>
                                <button type="submit" class="btn btn-small">Aggiorna</button>
                            </form>
                        </td>
                        <td data-label="Totale"><strong><%= FormatUtil.euro(item.getTotale()) %></strong></td>
                        <td>
                            <form action="<%= ctx %>/carrello" method="post">
                                <input type="hidden" name="action" value="rimuovi">
                                <input type="hidden" name="id" value="<%= p.getIdProdotto() %>">
                                <button type="submit" class="btn btn-small">Rimuovi</button>
                            </form>
                        </td>
                    </tr>
                <% } %>
                </tbody>
            </table>
        </div>

        <div class="cart-summary">
            <p>Articoli: <strong><%= carrello.getNumeroArticoli() %></strong></p>
            <p class="cart-total">Totale: <strong><%= FormatUtil.euro(carrello.getTotale()) %></strong></p>
            <p class="small">di cui IVA <%= FormatUtil.euro(carrello.getTotaleIva()) %> &middot; spese di spedizione calcolate al checkout</p>

            <% if (loggato) { %>
                <a class="btn btn-primary" href="<%= ctx %>/account/checkout">Procedi all'ordine</a>
            <% } else { %>
                <%-- /account/checkout is guarded by UserFilter: it sends the guest to the login
                     and, after login or sign-up, back to the checkout with the same cart --%>
                <a class="btn btn-primary" href="<%= ctx %>/account/checkout">Procedi all'ordine</a>
                <p class="small">Ti chiederemo di accedere o registrarti: il carrello resta salvato.</p>
            <% } %>

            <%-- Inline confirmation, same component as the admin delete --%>
            <div class="confirm-delete">
                <button type="button" class="btn js-confirm-open">Svuota carrello</button>
                <form action="<%= ctx %>/carrello" method="post" class="confirm-box" hidden>
                    <input type="hidden" name="action" value="svuota">
                    <span>Vuoi davvero svuotare il carrello?</span>
                    <button type="submit" class="btn btn-danger">Svuota</button>
                    <button type="button" class="btn js-confirm-cancel">Annulla</button>
                </form>
            </div>
        </div>
    <% } %>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
