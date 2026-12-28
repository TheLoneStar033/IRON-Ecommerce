<%@ page pageEncoding="UTF-8" %><%--
  Included inside <head> of every page with <jsp:include page="/WEB-INF/fragments/head.jsp"/>:
  common meta tags, stylesheet and script. Each page writes its own <title>.
--%>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css">
<script src="<%= request.getContextPath() %>/js/app.js" defer></script>
