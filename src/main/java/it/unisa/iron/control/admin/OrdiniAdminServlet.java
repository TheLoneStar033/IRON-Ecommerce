package it.unisa.iron.control.admin;

import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import it.unisa.iron.control.SessionKeys;
import it.unisa.iron.model.Ordine;
import it.unisa.iron.model.Utente;
import it.unisa.iron.model.dao.OrdineDAO;
import it.unisa.iron.model.dao.UtenteDAO;
import it.unisa.iron.model.util.FormatUtil;
import it.unisa.iron.model.util.Validator;

/**
 * Gestione ordini dell'amministratore (protetta da AdminFilter su /admin/*).
 *
 * GET  /admin/ordini?f_da=2026-12-01&amp;f_a=2026-12-31&amp;f_cliente=rossi&amp;f_utente=2&amp;f_stato=SPEDITO
 *      tutti i filtri sono facoltativi; in alto numero di ordini e incasso.
 * POST action=stato, id, nuovo (nuovo stato), più i filtri f_*:
 *      cambia lo stato secondo le regole di Ordine.Stato (annullare rimette i prodotti in magazzino)
 *      e torna alla stessa lista filtrata.
 */
@WebServlet("/admin/ordini")
public class OrdiniAdminServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final int CLIENTE_MAX = 100;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Filtri f = Filtri.leggi(request);

        if (f.errore != null) {
            request.setAttribute(SessionKeys.FORM_ERROR, f.errore);
        }
        try {
            List<Ordine> ordini = new OrdineDAO().doRetrieveFiltrati(f.da, f.a, f.idUtente, f.cliente, f.stato);
            BigDecimal incasso = BigDecimal.ZERO;
            for (Ordine o : ordini) {
                if (o.getStato() != Ordine.Stato.ANNULLATO) {
                    incasso = incasso.add(o.getTotale());
                }
            }
            request.setAttribute("ordini", ordini);
            request.setAttribute("incasso", incasso);
            if (f.idUtente != null) {
                Utente c = new UtenteDAO().doRetrieveByKey(f.idUtente);
                request.setAttribute("clienteSelezionato", c);
            }
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento degli ordini", e);
        }
        request.setAttribute("filtri", f);
        request.getRequestDispatcher("/admin/ordini.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        String target = request.getContextPath() + "/admin/ordini" + Filtri.leggi(request).queryString();

        if (!"stato".equals(request.getParameter("action"))) {
            session.setAttribute(SessionKeys.FLASH_ERROR, "Operazione non valida.");
            response.sendRedirect(target);
            return;
        }
        int id;
        Ordine.Stato nuovo;
        try {
            id = Integer.parseInt(request.getParameter("id"));
            nuovo = Ordine.Stato.valueOf(request.getParameter("nuovo"));
        } catch (IllegalArgumentException | NullPointerException e) {   // comprende NumberFormatException
            session.setAttribute(SessionKeys.FLASH_ERROR, "Richiesta non valida.");
            response.sendRedirect(target);
            return;
        }

        try {
            OrdineDAO dao = new OrdineDAO();
            Ordine ordine = dao.doRetrieveByKey(id);   // lo stato attuale si legge dal database
            if (ordine == null) {
                session.setAttribute(SessionKeys.FLASH_ERROR, "Ordine #" + id + " non trovato.");
            } else if (!ordine.getStato().puoPassareA(nuovo)) {
                session.setAttribute(SessionKeys.FLASH_ERROR, "Un ordine " + FormatUtil.stato(ordine.getStato()).toLowerCase()
                        + " non può diventare " + FormatUtil.stato(nuovo).toLowerCase() + ".");
            } else {
                dao.doAggiornaStato(id, nuovo);
                session.setAttribute(SessionKeys.FLASH_SUCCESS, nuovo == Ordine.Stato.ANNULLATO
                        ? "Ordine #" + id + " annullato: i prodotti sono tornati disponibili in magazzino."
                        : "Ordine #" + id + " aggiornato: " + FormatUtil.stato(nuovo).toLowerCase() + ".");
            }
        } catch (SQLException e) {
            throw new ServletException("Errore nell'aggiornamento dell'ordine", e);
        }
        response.sendRedirect(target);
    }

    /** Validated filter values, shared by GET (search) and POST (redirect back). */
    public static final class Filtri {
        public LocalDate da;
        public LocalDate a;
        public Integer idUtente;
        public String cliente = "";
        public Ordine.Stato stato;
        public String errore;

        static Filtri leggi(HttpServletRequest r) {
            Filtri f = new Filtri();
            f.da = data(r.getParameter("f_da"), f, "La data iniziale non è valida.");
            f.a = data(r.getParameter("f_a"), f, "La data finale non è valida.");
            if (f.da != null && f.a != null && f.da.isAfter(f.a)) {
                f.errore = "La data iniziale è successiva a quella finale: le date sono state invertite.";
                LocalDate t = f.da;
                f.da = f.a;
                f.a = t;
            }
            try {
                String u = r.getParameter("f_utente");
                f.idUtente = (u == null || u.isEmpty()) ? null : Integer.valueOf(u);
            } catch (NumberFormatException e) {
                f.idUtente = null;
            }
            String c = Validator.clean(r.getParameter("f_cliente"));
            f.cliente = c.length() > CLIENTE_MAX ? c.substring(0, CLIENTE_MAX) : c;
            try {
                String s = r.getParameter("f_stato");
                f.stato = (s == null || s.isEmpty()) ? null : Ordine.Stato.valueOf(s);
            } catch (IllegalArgumentException e) {
                f.stato = null;
            }
            return f;
        }

        private static LocalDate data(String s, Filtri f, String msg) {
            if (s == null || s.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(s);   // yyyy-MM-dd, as sent by <input type="date">
            } catch (DateTimeParseException e) {
                f.errore = msg;
                return null;
            }
        }

        public boolean isAttivo() {
            return da != null || a != null || idUtente != null || !cliente.isEmpty() || stato != null;
        }

        /** "?f_da=...&amp;..." rebuilt from validated values only (safe to put in a redirect). */
        public String queryString() {
            StringBuilder q = new StringBuilder();
            add(q, "f_da", da == null ? null : da.toString());
            add(q, "f_a", a == null ? null : a.toString());
            add(q, "f_utente", idUtente == null ? null : idUtente.toString());
            add(q, "f_cliente", cliente.isEmpty() ? null : cliente);
            add(q, "f_stato", stato == null ? null : stato.name());
            return q.toString();
        }

        private static void add(StringBuilder q, String k, String v) {
            if (v == null) {
                return;
            }
            q.append(q.length() == 0 ? '?' : '&').append(k).append('=');
            try {
                q.append(URLEncoder.encode(v, "UTF-8"));
            } catch (UnsupportedEncodingException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
