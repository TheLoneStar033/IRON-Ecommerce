<%@ page pageEncoding="UTF-8" import="it.unisa.iron.control.SessionKeys, it.unisa.iron.model.util.HtmlUtil" %>
<%--
  Inline messages (never alert()):
  - flash success/error from the session, set before a redirect, shown once then removed;
  - formError from the request, set before a forward back to a form.
--%>
<%
    Object flashOk = session.getAttribute(SessionKeys.FLASH_SUCCESS);
    Object flashKo = session.getAttribute(SessionKeys.FLASH_ERROR);
    Object formError = request.getAttribute(SessionKeys.FORM_ERROR);
    session.removeAttribute(SessionKeys.FLASH_SUCCESS);
    session.removeAttribute(SessionKeys.FLASH_ERROR);
%>
<% if (flashOk != null) { %>
    <div class="message message-success" role="status">
        <span><%= HtmlUtil.escape(flashOk) %></span>
        <button type="button" class="message-close" aria-label="Chiudi">&times;</button>
    </div>
<% } %>
<% if (flashKo != null) { %>
    <div class="message message-error" role="alert">
        <span><%= HtmlUtil.escape(flashKo) %></span>
        <button type="button" class="message-close" aria-label="Chiudi">&times;</button>
    </div>
<% } %>
<% if (formError != null) { %>
    <div class="message message-error" role="alert">
        <span><%= HtmlUtil.escape(formError) %></span>
    </div>
<% } %>
