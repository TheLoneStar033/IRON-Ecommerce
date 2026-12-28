package it.unisa.iron.control;

/** Names of session/application attributes shared by servlets, filters and JSPs. */
public final class SessionKeys {

    /** Logged user (Utente bean, without password hash/salt). */
    public static final String UTENTE = "utente";
    /** Shopping cart (Carrello), also for guests. */
    public static final String CARRELLO = "carrello";
    /** One-shot confirmation message shown (and removed) by fragments/messages.jsp. */
    public static final String FLASH_SUCCESS = "flashSuccess";
    /** One-shot error message shown (and removed) by fragments/messages.jsp. */
    public static final String FLASH_ERROR = "flashError";
    /** Request attribute for an inline form error (forward, not redirect). */
    public static final String FORM_ERROR = "formError";
    /**
     * Page a guest asked for before being sent to the login (e.g. /IRON/account/checkout).
     * Set only by the filters, server-side, so it can never point outside the site.
     */
    public static final String DOPO_LOGIN = "dopoLogin";
    /** Application attribute: List&lt;Categoria&gt; for the navigation menu. */
    public static final String CATEGORIE = "categorie";

    private SessionKeys() {
    }

    /** Called by the filters: remembers a GET page so the login can come back to it. */
    public static void ricordaPagina(javax.servlet.http.HttpServletRequest request) {
        if ("GET".equals(request.getMethod())) {
            String q = request.getQueryString();
            request.getSession().setAttribute(DOPO_LOGIN, request.getRequestURI() + (q == null ? "" : "?" + q));
        }
    }

    /**
     * Called after a successful login/sign-up: returns (and forgets) the remembered page,
     * or null. Only paths inside this web application are accepted.
     */
    public static String prendiPagina(javax.servlet.http.HttpServletRequest request) {
        javax.servlet.http.HttpSession s = request.getSession();
        Object v = s.getAttribute(DOPO_LOGIN);
        s.removeAttribute(DOPO_LOGIN);
        String ctx = request.getContextPath() + "/";
        if (v instanceof String) {
            String url = (String) v;
            if (url.startsWith(ctx) && !url.startsWith("//") && !url.contains("\\") && !url.contains("\r") && !url.contains("\n")) {
                return url;
            }
        }
        return null;
    }
}
