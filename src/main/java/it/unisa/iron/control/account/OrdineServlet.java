package it.unisa.iron.control.account;

import java.io.IOException;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.control.SessionKeys;
import it.unisa.iron.model.Ordine;
import it.unisa.iron.model.Utente;
import it.unisa.iron.model.dao.OrdineDAO;

/**
 * One order, in two views:
 *   /account/ordine?id=5   order detail
 *   /account/fattura?id=5  printable invoice (print / "save as PDF" from the browser)
 * A customer can only open their own orders (anyone else's id gives 404, so
 * order ids cannot be probed); an admin can open every order.
 */
@WebServlet({"/account/ordine", "/account/fattura"})
public class OrdineServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Utente utente = (Utente) request.getSession().getAttribute(SessionKeys.UTENTE);
        int id;
        try {
            id = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Ordine ordine;
        try {
            ordine = new OrdineDAO().doRetrieveByKey(id);
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento dell'ordine", e);
        }
        if (ordine == null || (ordine.getIdUtente() != utente.getIdUtente() && !utente.isAdmin())) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        request.setAttribute("ordine", ordine);
        boolean fattura = request.getServletPath().endsWith("/fattura");
        String view = fattura ? "/WEB-INF/views/account/fattura.jsp" : "/WEB-INF/views/account/ordine.jsp";
        request.getRequestDispatcher(view).forward(request, response);
    }
}
