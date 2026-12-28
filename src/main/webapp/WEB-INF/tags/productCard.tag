<%@ tag pageEncoding="UTF-8" body-content="empty"
        description="Product card used by the home page and the catalog"
        import="it.unisa.iron.model.Prodotto, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%@ attribute name="prodotto" required="true" rtexprvalue="true" type="it.unisa.iron.model.Prodotto"
        description="The product to show" %>
<%@ attribute name="ritorno" required="true" rtexprvalue="true" type="java.lang.String"
        description="Where the cart servlet redirects after 'add': home or catalogo" %>
<%--
  JSP tag file (standard JSP 2.0, no external library). Usage:
    <%@ taglib prefix="iron" tagdir="/WEB-INF/tags" %>
    <iron:productCard prodotto="<%= p %>" ritorno="home"/>
  For ritorno = "catalogo" the current categoria/q/ordine request parameters are
  sent along so the user comes back to the same listing.
--%>
<%
    Prodotto p = prodotto;
    String ctx = request.getContextPath();
%>
<article class="product-card">
    <a class="product-link" href="<%= ctx %>/prodotto?id=<%= p.getIdProdotto() %>">
        <% if (p.getImmagine() != null && !p.getImmagine().isEmpty()) { %>
            <img src="<%= ctx %>/<%= HtmlUtil.escape(p.getImmagine()) %>" alt="<%= HtmlUtil.escape(p.getNome()) %>" loading="lazy">
        <% } else { %>
            <div class="img-placeholder" aria-hidden="true">IRON</div>
        <% } %>
        <h2><%= HtmlUtil.escape(p.getNome()) %></h2>
    </a>
    <p class="price"><%= FormatUtil.euro(p.getPrezzoIvato()) %> <span class="small">IVA incl.</span></p>
    <% if (p.getDisponibilita() > 0) { %>
        <form action="<%= ctx %>/carrello" method="post" class="card-actions">
            <input type="hidden" name="action" value="aggiungi">
            <input type="hidden" name="id" value="<%= p.getIdProdotto() %>">
            <input type="hidden" name="quantita" value="1">
            <input type="hidden" name="ritorno" value="<%= HtmlUtil.escape(ritorno) %>">
            <% if ("catalogo".equals(ritorno)) {
                   for (String par : new String[] {"categoria", "q", "ordine"}) {
                       String v = request.getParameter(par);
                       if (v != null) { %>
                <input type="hidden" name="<%= par %>" value="<%= HtmlUtil.escape(v) %>">
            <%         }
                   }
               } %>
            <button type="submit" class="btn btn-primary btn-small">Aggiungi al carrello</button>
        </form>
    <% } else { %>
        <p class="badge badge-out">Non disponibile</p>
    <% } %>
</article>
