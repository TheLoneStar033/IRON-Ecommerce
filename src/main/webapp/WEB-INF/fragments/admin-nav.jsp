<%@ page pageEncoding="UTF-8" %>
<%--
  Admin area menu, included at the top of every page in /admin/.
  The page passes the active section: <jsp:include page="..."><jsp:param name="sezione" value="ordini"/></jsp:include>
--%>
<%
    String sezione = request.getParameter("sezione");
    String adminCtx = request.getContextPath();
%>
<nav class="admin-nav no-print" aria-label="Area amministratore">
    <span class="admin-badge">Area admin</span>
    <a href="<%= adminCtx %>/admin/ordini"<%= "ordini".equals(sezione) ? " aria-current=\"page\"" : "" %>>Ordini</a>
    <a href="<%= adminCtx %>/admin/prodotti"<%= "prodotti".equals(sezione) ? " aria-current=\"page\"" : "" %>>Prodotti</a>
</nav>
