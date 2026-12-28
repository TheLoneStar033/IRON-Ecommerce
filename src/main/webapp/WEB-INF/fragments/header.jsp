<%@ page pageEncoding="UTF-8" import="it.unisa.iron.model.Utente, it.unisa.iron.model.Carrello,
        it.unisa.iron.control.SessionKeys, it.unisa.iron.model.util.HtmlUtil" %>
<%
    String ctx = request.getContextPath();
    Utente utenteLoggato = (Utente) session.getAttribute(SessionKeys.UTENTE);
    Carrello carrelloHeader = (Carrello) session.getAttribute(SessionKeys.CARRELLO);
    int articoli = carrelloHeader == null ? 0 : carrelloHeader.getNumeroArticoli();
    String qAttuale = request.getParameter("q");
%>
<header class="site-header no-print">
    <div class="container header-inner">
        <a class="logo" href="<%= ctx %>/home">IRON</a>

        <%-- Works without JS (GET /catalogo?q=); app.js adds live suggestions via /api/suggerimenti --%>
        <form class="search" action="<%= ctx %>/catalogo" method="get" role="search">
            <label for="search-input" class="visually-hidden">Cerca prodotti</label>
            <input type="search" id="search-input" name="q" placeholder="Cerca prodotti…" maxlength="100"
                   autocomplete="off" value="<%= HtmlUtil.escape(qAttuale) %>"
                   role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="search-suggestions">
            <button type="submit" class="btn btn-primary btn-small">Cerca</button>
            <ul id="search-suggestions" class="suggestions" role="listbox" hidden></ul>
        </form>

        <nav class="user-menu" aria-label="Account">
            <a href="<%= ctx %>/carrello" class="cart-link">Carrello<% if (articoli > 0) { %> <span class="cart-count"><%= articoli %></span><% } %></a>
            <% if (utenteLoggato == null) { %>
                <a href="<%= ctx %>/login">Accedi</a>
                <a href="<%= ctx %>/registrazione">Registrati</a>
            <% } else { %>
                <a href="<%= ctx %>/account/profilo" class="greeting" title="Il mio profilo">Ciao, <%= HtmlUtil.escape(utenteLoggato.getNome()) %></a>
                <a href="<%= ctx %>/account/ordini">I miei ordini</a>
                <% if (utenteLoggato.isAdmin()) { %>
                    <a href="<%= ctx %>/admin/ordini">Area admin</a>
                <% } %>
                <form action="<%= ctx %>/logout" method="post" class="inline-form">
                    <button type="submit" class="link-button">Esci</button>
                </form>
            <% } %>
        </nav>
    </div>
</header>
