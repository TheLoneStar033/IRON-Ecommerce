package it.unisa.iron.control;

import java.io.IOException;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.model.dao.ProdottoDAO;

/** Home page: loads the product showcase and forwards to the JSP (no HTML here). */
@WebServlet("/home")
public class HomeServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        try {
            request.setAttribute("prodotti", new ProdottoDAO().doRetrieveAll("created_at DESC"));
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento dei prodotti", e); // -> 500.jsp
        }
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
