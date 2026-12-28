<%@ page pageEncoding="UTF-8" import="it.unisa.iron.model.Prodotto, it.unisa.iron.model.util.HtmlUtil, it.unisa.iron.model.util.FormatUtil" %>
<%--
  Scheda di un prodotto, usata dalla home e dal catalogo.
  La pagina che la include mette il prodotto nella request prima del jsp:include:
      request.setAttribute("prodotto", p);
      <jsp:include page="/WEB-INF/fragments/product-card.jsp"/>
--%>
<%
    Prodotto p = (Prodotto) request.getAttribute("prodotto");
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
        <%-- aggiunge 1 pezzo al carrello; dopo l'aggiunta la CarrelloServlet porta al carrello --%>
        <form action="<%= ctx %>/carrello" method="post" class="card-actions">
            <input type="hidden" name="action" value="aggiungi">
            <input type="hidden" name="id" value="<%= p.getIdProdotto() %>">
            <input type="hidden" name="quantita" value="1">
            <button type="submit" class="btn btn-primary btn-small">Aggiungi al carrello</button>
        </form>
    <% } else { %>
        <p class="badge badge-out">Non disponibile</p>
    <% } %>
</article>
