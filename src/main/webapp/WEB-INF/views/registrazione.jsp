<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"
         import="java.util.Map, java.util.Collections, it.unisa.iron.model.util.HtmlUtil" %>
<%!
    /** Value previously typed for a field (escaped), or "". */
    private static String val(Map<String, String> m, String k) {
        return HtmlUtil.escape(m.get(k));
    }
%>
<%
    @SuppressWarnings("unchecked")
    Map<String, String> valori = (Map<String, String>) request.getAttribute("valori");
    @SuppressWarnings("unchecked")
    Map<String, String> errori = (Map<String, String>) request.getAttribute("errori");
    if (valori == null) valori = Collections.emptyMap();
    if (errori == null) errori = Collections.emptyMap();
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="it">
<head>
    <title>Registrati &middot; IRON</title>
    <jsp:include page="/WEB-INF/fragments/head.jsp"/>
    <script src="<%= ctx %>/js/registrazione.js" defer></script>
</head>
<body>
<jsp:include page="/WEB-INF/fragments/header.jsp"/>
<jsp:include page="/WEB-INF/fragments/nav.jsp"/>

<main class="container narrow">
    <h1>Crea il tuo account</h1>
    <jsp:include page="/WEB-INF/fragments/messages.jsp"/>
    <%-- Client-side summary (shown by registrazione.js), never alert() --%>
    <div id="form-summary" class="message message-error" role="alert" hidden></div>

    <%-- novalidate: errors are shown inline by our JS instead of the browser's native bubbles;
         the server validates everything again anyway. --%>
    <form id="form-registrazione" action="<%= ctx %>/registrazione" method="post" class="form" novalidate>

        <label for="nome">Nome</label>
        <input type="text" id="nome" name="nome" maxlength="80" autocomplete="given-name"
               value="<%= val(valori, "nome") %>" class="<%= errori.containsKey("nome") ? "invalid" : "" %>"
               aria-describedby="err-nome">
        <p class="field-error" id="err-nome" aria-live="polite"><%= HtmlUtil.escape(errori.get("nome")) %></p>

        <label for="cognome">Cognome</label>
        <input type="text" id="cognome" name="cognome" maxlength="80" autocomplete="family-name"
               value="<%= val(valori, "cognome") %>" class="<%= errori.containsKey("cognome") ? "invalid" : "" %>"
               aria-describedby="err-cognome">
        <p class="field-error" id="err-cognome" aria-live="polite"><%= HtmlUtil.escape(errori.get("cognome")) %></p>

        <label for="username">Username</label>
        <input type="text" id="username" name="username" maxlength="50" autocomplete="username"
               value="<%= val(valori, "username") %>" class="<%= errori.containsKey("username") ? "invalid" : "" %>"
               aria-describedby="err-username">
        <p class="field-error" id="err-username" aria-live="polite"><%= HtmlUtil.escape(errori.get("username")) %></p>

        <label for="email">Email</label>
        <input type="email" id="email" name="email" maxlength="255" autocomplete="email"
               value="<%= val(valori, "email") %>" class="<%= errori.containsKey("email") ? "invalid" : "" %>"
               aria-describedby="err-email">
        <p class="field-error" id="err-email" aria-live="polite"><%= HtmlUtil.escape(errori.get("email")) %></p>

        <label for="password">Password</label>
        <input type="password" id="password" name="password" maxlength="128" autocomplete="new-password"
               class="<%= errori.containsKey("password") ? "invalid" : "" %>" aria-describedby="err-password">
        <p class="field-error" id="err-password" aria-live="polite"><%= errori.containsKey("password")
                ? HtmlUtil.escape(errori.get("password")) : "" %></p>

        <label for="conferma">Conferma password</label>
        <input type="password" id="conferma" name="conferma" maxlength="128" autocomplete="new-password"
               class="<%= errori.containsKey("conferma") ? "invalid" : "" %>" aria-describedby="err-conferma">
        <p class="field-error" id="err-conferma" aria-live="polite"><%= HtmlUtil.escape(errori.get("conferma")) %></p>

        <p class="small">La password deve avere almeno 8 caratteri, con almeno una lettera e un numero.</p>

        <button type="submit" class="btn btn-primary">Registrati</button>
    </form>

    <p>Hai già un account? <a href="<%= ctx %>/login">Accedi</a></p>
</main>

<jsp:include page="/WEB-INF/fragments/footer.jsp"/>
</body>
</html>
