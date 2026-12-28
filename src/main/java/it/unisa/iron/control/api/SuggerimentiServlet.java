package it.unisa.iron.control.api;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.model.Prodotto;
import it.unisa.iron.model.dao.ProdottoDAO;
import it.unisa.iron.model.util.FormatUtil;
import it.unisa.iron.model.util.JsonUtil;
import it.unisa.iron.model.util.Validator;

/**
 * Search-bar suggestions (Fetch API). JSON only.
 *
 *   GET /api/suggerimenti?q=rtx
 *   -> [{"id":1,"nome":"Scheda video RTX 4070 12GB","prezzo":"669,78 €"}]
 *
 * Fewer than 2 characters -> empty array, no query.
 */
@WebServlet("/api/suggerimenti")
public class SuggerimentiServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int MIN_CHARS = 2;
    private static final int MAX_CHARS = 100;
    private static final int LIMIT = 8;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String q = Validator.clean(request.getParameter("q"));
        List<Prodotto> risultati = Collections.emptyList();
        if (q.length() >= MIN_CHARS && q.length() <= MAX_CHARS) {
            try {
                risultati = new ProdottoDAO().doSearchByNome(q, LIMIT);
            } catch (SQLException e) {
                throw new ServletException("Errore nella ricerca", e);
            }
        }

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < risultati.size(); i++) {
            Prodotto p = risultati.get(i);
            if (i > 0) {
                json.append(',');
            }
            json.append("{\"id\":").append(p.getIdProdotto())
                .append(",\"nome\":").append(JsonUtil.quote(p.getNome()))
                .append(",\"prezzo\":").append(JsonUtil.quote(FormatUtil.euro(p.getPrezzoIvato())))
                .append('}');
        }
        json.append(']');

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.print(json);
        }
    }
}
