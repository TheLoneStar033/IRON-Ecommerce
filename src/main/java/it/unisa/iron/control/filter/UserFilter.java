package it.unisa.iron.control.filter;

import java.io.IOException;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import it.unisa.iron.control.SessionKeys;

/** Requires a logged-in user (any role) for the registered-user area /account/*. */
public class UserFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute(SessionKeys.UTENTE) == null) {
            SessionKeys.ricordaPagina(request);   // come back here after the login
            boolean checkout = request.getRequestURI().endsWith("/account/checkout");
            request.getSession().setAttribute(SessionKeys.FLASH_ERROR, checkout
                    ? "Accedi o registrati per completare l'ordine: il tuo carrello resta salvato."
                    : "Accedi per visualizzare questa pagina.");
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        chain.doFilter(request, response);
    }
}
