package it.unisa.iron.control;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.model.Categoria;
import it.unisa.iron.model.Prodotto;
import it.unisa.iron.model.dao.ProdottoDAO;
import it.unisa.iron.model.util.Validator;

/**
 * Catalog listing.
 *   /catalogo                  all products
 *   /catalogo?categoria=3      one category (404 if it does not exist)
 *   /catalogo?q=rtx            full-text search on name and description
 *   &amp;ordine=prezzo_asc|prezzo_desc|nome|novita
 */
@WebServlet("/catalogo")
public class CatalogoServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** UI sort keys -> DAO ORDER BY clauses (the DAO whitelists them again). */
    private static final Map<String, String> ORDINI;
    static {
        Map<String, String> m = new HashMap<>();
        m.put("nome", "nome");
        m.put("prezzo_asc", "prezzo");
        m.put("prezzo_desc", "prezzo DESC");
        m.put("novita", "created_at DESC");
        ORDINI = Collections.unmodifiableMap(m);
    }

    public static final int Q_MAX = 100;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String ordine = request.getParameter("ordine");
        if (!ORDINI.containsKey(ordine)) {
            ordine = "nome";
        }
        String q = Validator.clean(request.getParameter("q"));
        if (q.length() > Q_MAX) {
            q = q.substring(0, Q_MAX);
        }
        String categoriaParam = request.getParameter("categoria");

        ProdottoDAO dao = new ProdottoDAO();
        List<Prodotto> prodotti;
        String titolo;
        try {
            if (categoriaParam != null) {
                Categoria categoria = trovaCategoria(categoriaParam);
                if (categoria == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                prodotti = dao.doRetrieveByCategoria(categoria.getIdCategoria(), ORDINI.get(ordine));
                titolo = categoria.getNome();
                request.setAttribute("categoria", categoria);
            } else if (!q.isEmpty()) {
                prodotti = dao.doSearch(q, ORDINI.get(ordine));
                titolo = "Risultati per \u201C" + q + "\u201D";
            } else {
                prodotti = dao.doRetrieveAll(ORDINI.get(ordine));
                titolo = "Tutti i prodotti";
            }
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento del catalogo", e);
        }

        request.setAttribute("prodotti", prodotti);
        request.setAttribute("titolo", titolo);
        request.setAttribute("q", q);
        request.setAttribute("ordine", ordine);
        request.getRequestDispatcher("/WEB-INF/views/catalogo.jsp").forward(request, response);
    }

    /** Looks the category up in the list loaded at startup (no extra query). */
    private Categoria trovaCategoria(String param) {
        int id;
        try {
            id = Integer.parseInt(param);
        } catch (NumberFormatException e) {
            return null;
        }
        @SuppressWarnings("unchecked")
        List<Categoria> categorie = (List<Categoria>) getServletContext().getAttribute(SessionKeys.CATEGORIE);
        if (categorie != null) {
            for (Categoria c : categorie) {
                if (c.getIdCategoria() == id) {
                    return c;
                }
            }
        }
        return null;
    }
}
