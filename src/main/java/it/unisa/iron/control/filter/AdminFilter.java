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
import it.unisa.iron.model.Utente;

/**
 * Programmatic authorization for /admin/* (servlets and the JSPs in webapp/admin/).
 * Not logged in -> redirect to the login page; logged in but not admin -> 403.
 */
public class AdminFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        HttpSession session = request.getSession(false);
        Utente utente = (session == null) ? null : (Utente) session.getAttribute(SessionKeys.UTENTE);

        if (utente == null) {
            SessionKeys.ricordaPagina(request);   // come back here after the login
            request.getSession().setAttribute(SessionKeys.FLASH_ERROR,
                    "Accedi con un account amministratore per continuare.");
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!utente.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        // admin pages must never be served from the browser cache after logout
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        chain.doFilter(request, response);
    }
}
