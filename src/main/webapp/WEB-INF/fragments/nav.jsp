<%@ page pageEncoding="UTF-8" import="java.util.List, it.unisa.iron.model.Categoria, it.unisa.iron.control.SessionKeys, it.unisa.iron.model.util.HtmlUtil" %>
<%
    String navCtx = request.getContextPath();
    @SuppressWarnings("unchecked")
    List<Categoria> categorie = (List<Categoria>) application.getAttribute(SessionKeys.CATEGORIE);
    String categoriaAttiva = request.getParameter("categoria");
    // after a servlet forward getRequestURI() is the JSP path: the original URL is in this attribute
    String uriOriginale = (String) request.getAttribute("javax.servlet.forward.request_uri");
    if (uriOriginale == null) uriOriginale = request.getRequestURI();
    boolean tuttoAttivo = uriOriginale.endsWith("/catalogo") && categoriaAttiva == null && request.getParameter("q") == null;
%>
<nav class="main-nav no-print" aria-label="Categorie">
    <div class="container">
        <ul>
            <li><a href="<%= navCtx %>/catalogo"<%= tuttoAttivo ? " aria-current=\"page\"" : "" %>>Tutto</a></li>
            <% if (categorie != null) {
                   for (Categoria c : categorie) {
                       boolean attiva = String.valueOf(c.getIdCategoria()).equals(categoriaAttiva); %>
                <li><a href="<%= navCtx %>/catalogo?categoria=<%= c.getIdCategoria() %>"<%= attiva ? " aria-current=\"page\"" : "" %>><%= HtmlUtil.escape(c.getNome()) %></a></li>
            <%     }
               } %>
        </ul>
    </div>
</nav>
