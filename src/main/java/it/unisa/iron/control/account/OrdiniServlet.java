package it.unisa.iron.control.account;

import java.io.IOException;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.control.SessionKeys;
import it.unisa.iron.model.Utente;
import it.unisa.iron.model.dao.OrdineDAO;

/** The logged user's order history, newest first. */
@WebServlet("/account/ordini")
public class OrdiniServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Utente utente = (Utente) request.getSession().getAttribute(SessionKeys.UTENTE);
        try {
            request.setAttribute("ordini", new OrdineDAO().doRetrieveByUtente(utente.getIdUtente()));
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento degli ordini", e);
        }
        request.getRequestDispatcher("/WEB-INF/views/account/ordini.jsp").forward(request, response);
    }
}
