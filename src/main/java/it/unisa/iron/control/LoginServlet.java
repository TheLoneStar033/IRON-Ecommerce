package it.unisa.iron.control;

import java.io.IOException;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import it.unisa.iron.model.Utente;
import it.unisa.iron.model.dao.UtenteDAO;
import it.unisa.iron.model.util.PasswordUtil;
import it.unisa.iron.model.util.Validator;

/**
 * Programmatic authentication. On success the Utente bean (without credentials)
 * is stored in the session; AdminFilter/UserFilter read it on every request.
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "/WEB-INF/views/login.jsp";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = Validator.cleanEmail(request.getParameter("email"));
        String password = request.getParameter("password");

        if (email.isEmpty() || password == null || password.isEmpty()) {
            showError(request, response, email, "Inserisci email e password.");
            return;
        }

        Utente utente;
        try {
            utente = new UtenteDAO().doRetrieveByEmail(email);
        } catch (SQLException e) {
            throw new ServletException("Errore durante il login", e);
        }

        if (utente == null
                || !PasswordUtil.verify(password, utente.getPasswordSalt(), utente.getPasswordHash())) {
            showError(request, response, email, "Email o password non corretti.");
            return;
        }

        utente.clearCredentials();
        HttpSession session = request.getSession();
        request.changeSessionId();                  // prevents session fixation
        session.setAttribute(SessionKeys.UTENTE, utente);
        session.setAttribute(SessionKeys.FLASH_SUCCESS, "Bentornato, " + utente.getNome() + "!");

        // back to the page that required the login (e.g. checkout), otherwise the usual start page
        String target = SessionKeys.prendiPagina(request);
        if (target == null) {
            target = request.getContextPath() + (utente.isAdmin() ? "/admin/ordini" : "/home");
        }
        response.sendRedirect(target);
    }

    private void showError(HttpServletRequest request, HttpServletResponse response, String email, String msg)
            throws ServletException, IOException {
        request.setAttribute(SessionKeys.FORM_ERROR, msg);
        request.setAttribute("email", email);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
