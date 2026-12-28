package it.unisa.iron.control;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.model.Categoria;
import it.unisa.iron.model.Prodotto;
import it.unisa.iron.model.dao.ProdottoDAO;

/** Product detail: /prodotto?id=5. Unknown or deleted products give the 404 page. */
@WebServlet("/prodotto")
public class ProdottoServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int id;
        try {
            id = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        Prodotto prodotto;
        try {
            prodotto = new ProdottoDAO().doRetrieveByKey(id);
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento del prodotto", e);
        }
        if (prodotto == null || prodotto.isEliminato()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        request.setAttribute("prodotto", prodotto);
        request.setAttribute("categoria", categoriaDi(prodotto));
        request.getRequestDispatcher("/WEB-INF/views/prodotto.jsp").forward(request, response);
    }

    private Categoria categoriaDi(Prodotto p) {
        @SuppressWarnings("unchecked")
        List<Categoria> categorie = (List<Categoria>) getServletContext().getAttribute(SessionKeys.CATEGORIE);
        if (categorie != null && p.getIdCategoria() != null) {
            for (Categoria c : categorie) {
                if (c.getIdCategoria() == p.getIdCategoria()) {
                    return c;
                }
            }
        }
        return null;
    }
}
