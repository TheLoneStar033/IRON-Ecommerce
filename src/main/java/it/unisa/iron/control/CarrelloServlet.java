package it.unisa.iron.control;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import it.unisa.iron.model.Carrello;
import it.unisa.iron.model.Carrello.CarrelloItem;
import it.unisa.iron.model.Prodotto;
import it.unisa.iron.model.dao.ProdottoDAO;

/**
 * Session cart, for guests and logged users.
 *
 * GET  /carrello  refreshes every line from the DB (price, stock, deleted
 *                 products) and shows the cart page.
 * POST /carrello  action = aggiungi | aggiorna | rimuovi | svuota, then
 *                 redirects (Post/Redirect/Get) with an inline message.
 *
 * After "aggiungi" the user goes back where they were: ritorno = prodotto |
 * catalogo | home. The target URL is rebuilt from known parameters only, never
 * taken from the request as is (no open redirect).
 */
@WebServlet("/carrello")
public class CarrelloServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    /** Returns the session cart, creating it on first use. */
    public static Carrello getCarrello(HttpSession session) {
        synchronized (session) {
            Carrello c = (Carrello) session.getAttribute(SessionKeys.CARRELLO);
            if (c == null) {
                c = new Carrello();
                session.setAttribute(SessionKeys.CARRELLO, c);
            }
            return c;
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Carrello carrello = getCarrello(session);
        try {
            if (aggiornaDalDatabase(carrello)) {
                request.setAttribute(SessionKeys.FORM_ERROR,
                        "Alcuni prodotti non sono più disponibili o le quantità sono state ridotte in base alle scorte.");
            }
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento del carrello", e);
        }
        request.setAttribute("carrello", carrello);
        request.getRequestDispatcher("/WEB-INF/views/carrello.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Carrello carrello = getCarrello(session);
        String action = request.getParameter("action");
        String target = request.getContextPath() + "/carrello";

        try {
            if ("aggiungi".equals(action)) {
                target = aggiungi(request, session, carrello);
            } else if ("aggiorna".equals(action)) {
                aggiorna(request, session, carrello);
            } else if ("rimuovi".equals(action)) {
                Integer id = parseInt(request.getParameter("id"));
                if (id != null && carrello.contiene(id)) {
                    carrello.rimuovi(id);
                    session.setAttribute(SessionKeys.FLASH_SUCCESS, "Prodotto rimosso dal carrello.");
                }
            } else if ("svuota".equals(action)) {
                carrello.svuota();
                session.setAttribute(SessionKeys.FLASH_SUCCESS, "Il carrello è stato svuotato.");
            } else {
                session.setAttribute(SessionKeys.FLASH_ERROR, "Operazione non valida.");
            }
        } catch (SQLException e) {
            throw new ServletException("Errore durante l'aggiornamento del carrello", e);
        }
        response.sendRedirect(target);
    }

    // ------------------------------------------------------------------ actions

    private String aggiungi(HttpServletRequest request, HttpSession session, Carrello carrello)
            throws SQLException {
        Integer id = parseInt(request.getParameter("id"));
        Integer quantita = parseInt(request.getParameter("quantita"));
        if (quantita == null) {
            quantita = 1;
        }
        String ctx = request.getContextPath();
        if (id == null || quantita < 1) {
            session.setAttribute(SessionKeys.FLASH_ERROR, "Richiesta non valida.");
            return ctx + "/carrello";
        }

        Prodotto prodotto = new ProdottoDAO().doRetrieveByKey(id);   // always the current price/stock
        if (prodotto == null || prodotto.isEliminato()) {
            session.setAttribute(SessionKeys.FLASH_ERROR, "Il prodotto richiesto non esiste.");
            return ctx + "/catalogo";
        }

        if (prodotto.getDisponibilita() <= 0) {
            session.setAttribute(SessionKeys.FLASH_ERROR, "\u201C" + prodotto.getNome() + "\u201D non è disponibile.");
        } else {
            int aggiunti = carrello.aggiungi(prodotto, quantita);
            if (aggiunti == 0) {
                session.setAttribute(SessionKeys.FLASH_ERROR,
                        "Hai già nel carrello la quantità massima disponibile di \u201C" + prodotto.getNome() + "\u201D.");
            } else if (aggiunti < quantita) {
                session.setAttribute(SessionKeys.FLASH_SUCCESS, "Aggiunti " + aggiunti + " pezzi di \u201C"
                        + prodotto.getNome() + "\u201D: è la quantità massima disponibile.");
            } else {
                session.setAttribute(SessionKeys.FLASH_SUCCESS,
                        "\u201C" + prodotto.getNome() + "\u201D aggiunto al carrello.");
            }
        }
        return urlRitorno(request, id);
    }

    private void aggiorna(HttpServletRequest request, HttpSession session, Carrello carrello)
            throws SQLException {
        Integer id = parseInt(request.getParameter("id"));
        Integer quantita = parseInt(request.getParameter("quantita"));
        if (id == null || quantita == null || quantita < 0 || !carrello.contiene(id)) {
            session.setAttribute(SessionKeys.FLASH_ERROR, "Quantità non valida.");
            return;
        }
        Prodotto prodotto = new ProdottoDAO().doRetrieveByKey(id);
        if (prodotto == null || prodotto.isEliminato()) {
            carrello.rimuovi(id);
            session.setAttribute(SessionKeys.FLASH_ERROR, "Il prodotto non è più disponibile ed è stato rimosso.");
            return;
        }
        carrello.aggiornaProdotto(prodotto);
        int impostata = carrello.setQuantita(id, quantita);
        if (impostata == 0) {
            session.setAttribute(SessionKeys.FLASH_SUCCESS, "Prodotto rimosso dal carrello.");
        } else if (impostata < quantita) {
            session.setAttribute(SessionKeys.FLASH_ERROR,
                    "Disponibili solo " + impostata + " pezzi: quantità aggiornata.");
        } else {
            session.setAttribute(SessionKeys.FLASH_SUCCESS, "Quantità aggiornata.");
        }
    }

    // ------------------------------------------------------------------ helpers

    /**
     * Ricarica dal database ogni prodotto del carrello (prezzo, IVA, scorte).
     * @return true se qualcosa è cambiato: prodotto eliminato, quantità ridotta,
     *         prezzo o IVA diversi da quelli che l'utente aveva visto
     */
    public static boolean aggiornaDalDatabase(Carrello carrello) throws SQLException {
        boolean cambiato = false;
        ProdottoDAO dao = new ProdottoDAO();
        for (CarrelloItem item : carrello.getItems()) {
            Prodotto vecchio = item.getProdotto();
            int id = vecchio.getIdProdotto();
            int prima = item.getQuantita();
            Prodotto fresco = dao.doRetrieveByKey(id);
            if (fresco == null || fresco.isEliminato()) {
                carrello.rimuovi(id);
                cambiato = true;
                continue;
            }
            boolean prezzoCambiato = vecchio.getPrezzo().compareTo(fresco.getPrezzo()) != 0
                    || vecchio.getIva().compareTo(fresco.getIva()) != 0;
            if (!carrello.aggiornaProdotto(fresco) || carrello.getQuantita(id) < prima || prezzoCambiato) {
                cambiato = true;
            }
        }
        return cambiato;
    }

    private static String urlRitorno(HttpServletRequest request, int idProdotto) {
        String ctx = request.getContextPath();
        String ritorno = request.getParameter("ritorno");
        if ("prodotto".equals(ritorno)) {
            return ctx + "/prodotto?id=" + idProdotto;
        }
        if ("home".equals(ritorno)) {
            return ctx + "/home";
        }
        if ("catalogo".equals(ritorno)) {
            StringBuilder url = new StringBuilder(ctx).append("/catalogo");
            char sep = '?';
            Integer categoria = parseInt(request.getParameter("categoria"));
            if (categoria != null) {
                url.append(sep).append("categoria=").append(categoria);
                sep = '&';
            }
            String q = request.getParameter("q");
            if (q != null && !q.trim().isEmpty() && q.length() <= CatalogoServlet.Q_MAX) {
                url.append(sep).append("q=").append(encode(q.trim()));
                sep = '&';
            }
            String ordine = request.getParameter("ordine");
            if (ordine != null && ordine.matches("[a-z_]{1,20}")) {
                url.append(sep).append("ordine=").append(ordine);
            }
            return url.toString();
        }
        return ctx + "/carrello";
    }

    private static Integer parseInt(String s) {
        try {
            return s == null ? null : Integer.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String encode(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
