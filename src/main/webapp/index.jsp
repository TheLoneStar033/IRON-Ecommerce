<%@ page pageEncoding="UTF-8" %>
<%-- Welcome file (web.xml): every page goes through its servlet, so send the browser to /home. --%>
<%
    response.sendRedirect(request.getContextPath() + "/home");
%>
