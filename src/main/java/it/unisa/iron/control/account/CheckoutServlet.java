package it.unisa.iron.control.account;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import it.unisa.iron.control.CarrelloServlet;
import it.unisa.iron.control.SessionKeys;
import it.unisa.iron.model.Carrello;
import it.unisa.iron.model.Carrello.CarrelloItem;
import it.unisa.iron.model.DettaglioOrdine;
import it.unisa.iron.model.Indirizzo;
import it.unisa.iron.model.MetodoPagamento;
import it.unisa.iron.model.Ordine;
import it.unisa.iron.model.Pagamento;
import it.unisa.iron.model.Spedizione;
import it.unisa.iron.model.Utente;
import it.unisa.iron.model.dao.CheckoutException;
import it.unisa.iron.model.dao.IndirizzoDAO;
import it.unisa.iron.model.dao.MetodoPagamentoDAO;
import it.unisa.iron.model.dao.OrdineDAO;
import it.unisa.iron.model.util.Validator;

/**
 * Checkout (logged users only: /account/* is guarded by UserFilter).
 *
 * GET  refreshes the cart from the DB and shows address, shipping and payment choices.
 * POST validates everything, then OrdineDAO.doSaveCompleto places the order in
 *      ONE transaction. On success the cart is emptied and the user is sent to
 *      the order page (Post/Redirect/Get).
 *
 * A one-time token in the session protects against double submission
 * (double click, refresh, back button) and against forged cross-site POSTs.
 *
 * Payment is SIMULATED: card data is validated (Luhn, expiry, CVV) but only
 * the last 4 digits are kept; the full number and CVV are never stored.
 */
@WebServlet("/account/checkout")
public class CheckoutServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final Logger LOG = Logger.getLogger(CheckoutServlet.class.getName());
    private static final String VIEW = "/WEB-INF/views/account/checkout.jsp";
    private static final String TOKEN = "checkoutToken";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Carrello carrello = CarrelloServlet.getCarrello(session);
        try {
            if (CarrelloServlet.aggiornaDalDatabase(carrello)) {
                request.setAttribute(SessionKeys.FORM_ERROR,
                        "Alcuni prodotti del carrello sono cambiati: controlla il riepilogo prima di confermare.");
            }
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento del carrello", e);
        }
        if (carrello.isVuoto()) {
            session.setAttribute(SessionKeys.FLASH_ERROR, "Il carrello è vuoto: aggiungi qualche prodotto prima di procedere.");
            response.sendRedirect(request.getContextPath() + "/carrello");
            return;
        }
        mostraForm(request, response, new HashMap<String, String>(), new HashMap<String, String>());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        String ctx = request.getContextPath();

        // ---- one-time token: consumed now, a new one is issued if the form is shown again
        String token = request.getParameter("token");
        synchronized (session) {
            Object atteso = session.getAttribute(TOKEN);
            session.removeAttribute(TOKEN);
            if (token == null || !token.equals(atteso)) {
                session.setAttribute(SessionKeys.FLASH_ERROR,
                        "La richiesta è scaduta o è già stata inviata. Controlla i tuoi ordini prima di riprovare.");
                response.sendRedirect(ctx + "/account/ordini");
                return;
            }
        }

        Utente utente = (Utente) session.getAttribute(SessionKeys.UTENTE);
        Carrello carrello = CarrelloServlet.getCarrello(session);
        if (carrello.isVuoto()) {
            session.setAttribute(SessionKeys.FLASH_ERROR, "Il carrello è vuoto.");
            response.sendRedirect(ctx + "/carrello");
            return;
        }

        Map<String, String> valori = new HashMap<>();
        Map<String, String> errori = new HashMap<>();
        try {
            Indirizzo indirizzo = leggiIndirizzo(request, utente, valori, errori);
            Spedizione.Tipo tipoSpedizione = leggiTipoSpedizione(request, valori, errori);
            MetodoPagamento metodo = leggiMetodo(request, utente, valori, errori);

            if (!errori.isEmpty()) {
                request.setAttribute(SessionKeys.FORM_ERROR, "Controlla i dati evidenziati.");
                mostraForm(request, response, valori, errori);
                return;
            }

            Ordine ordine = costruisciOrdine(utente, carrello, indirizzo, tipoSpedizione, metodo);
            // the total the user saw: cart (refreshed when the page was shown) + shipping
            BigDecimal atteso = carrello.getTotale().add(Spedizione.calcolaSpese(tipoSpedizione, carrello.getTotale()));
            int idOrdine = new OrdineDAO().doSaveCompleto(ordine, atteso);

            carrello.svuota();
            salvaDatiFacoltativi(request, utente, indirizzo, metodo);
            session.setAttribute(SessionKeys.FLASH_SUCCESS,
                    "Ordine confermato! Grazie per il tuo acquisto. Riceverai la merce entro "
                            + ordine.getSpedizione().getTipo().getGiorniLavorativi() + " giorni lavorativi.");
            response.sendRedirect(ctx + "/account/ordine?id=" + idOrdine);

        } catch (CheckoutException e) {
            // nothing was saved (rolled back): refresh the cart and explain
            try {
                CarrelloServlet.aggiornaDalDatabase(carrello);
            } catch (SQLException ignored) {
                // the cart page will retry
            }
            switch (e.getMotivo()) {
                case SCORTE_INSUFFICIENTI:
                    session.setAttribute(SessionKeys.FLASH_ERROR, "Nel frattempo le scorte di \u201C" + e.getNomeProdotto()
                            + "\u201D sono diminuite: abbiamo aggiornato il carrello. L'ordine non è stato effettuato.");
                    response.sendRedirect(ctx + "/carrello");
                    break;
                case PRODOTTO_NON_DISPONIBILE:
                    session.setAttribute(SessionKeys.FLASH_ERROR,
                            "Un prodotto non è più disponibile ed è stato rimosso dal carrello. L'ordine non è stato effettuato.");
                    response.sendRedirect(ctx + "/carrello");
                    break;
                default:
                    session.setAttribute(SessionKeys.FLASH_ERROR,
                            "I prezzi sono cambiati mentre completavi l'ordine: controlla il nuovo totale e conferma di nuovo.");
                    response.sendRedirect(ctx + "/account/checkout");
            }
        } catch (SQLException e) {
            throw new ServletException("Errore durante la conferma dell'ordine", e);
        }
    }

    // ------------------------------------------------------------------ form

    private void mostraForm(HttpServletRequest request, HttpServletResponse response,
                            Map<String, String> valori, Map<String, String> errori)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Utente utente = (Utente) session.getAttribute(SessionKeys.UTENTE);
        Carrello carrello = CarrelloServlet.getCarrello(session);
        try {
            List<Indirizzo> indirizzi = new IndirizzoDAO().doRetrieveByUtente(utente.getIdUtente());
            List<MetodoPagamento> metodi = new MetodoPagamentoDAO().doRetrieveByUtente(utente.getIdUtente());
            request.setAttribute("indirizzi", indirizzi);
            request.setAttribute("metodi", metodi);
            // defaults on first display
            if (!valori.containsKey("indirizzo")) {
                valori.put("indirizzo", indirizzi.isEmpty() ? "nuovo" : String.valueOf(indirizzi.get(0).getIdIndirizzo()));
                valori.put("ind_nome", utente.getNome());
                valori.put("ind_cognome", utente.getCognome());
            }
            if (!valori.containsKey("metodo")) {
                valori.put("metodo", metodi.isEmpty() ? "nuovo" : String.valueOf(metodi.get(0).getIdMetodo()));
                valori.put("pag_tipo", "CARTA");
            }
            if (!valori.containsKey("spedizione")) {
                valori.put("spedizione", Spedizione.Tipo.STANDARD.name());
            }
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento dei dati di checkout", e);
        }
        String token = UUID.randomUUID().toString();
        session.setAttribute(TOKEN, token);

        request.setAttribute("token", token);
        request.setAttribute("carrello", carrello);
        request.setAttribute("valori", valori);
        request.setAttribute("errori", errori);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private Indirizzo leggiIndirizzo(HttpServletRequest request, Utente utente,
                                     Map<String, String> valori, Map<String, String> errori) throws SQLException {
        String scelta = Validator.clean(request.getParameter("indirizzo"));
        valori.put("indirizzo", scelta);
        if (!"nuovo".equals(scelta)) {
            Indirizzo salvato = null;
            try {
                salvato = new IndirizzoDAO().doRetrieveByKeyAndUtente(Integer.parseInt(scelta), utente.getIdUtente());
            } catch (NumberFormatException ignored) {
                // falls through to the error below
            }
            if (salvato == null) {
                errori.put("indirizzo", "Scegli un indirizzo di spedizione.");
            }
            return salvato;
        }

        valori.put("salva_indirizzo", request.getParameter("salva_indirizzo") != null ? "1" : "");
        return FormDati.leggiIndirizzo(request, utente.getIdUtente(), valori, errori);
    }

    private Spedizione.Tipo leggiTipoSpedizione(HttpServletRequest request,
                                                Map<String, String> valori, Map<String, String> errori) {
        String s = Validator.clean(request.getParameter("spedizione"));
        valori.put("spedizione", s);
        try {
            return Spedizione.Tipo.valueOf(s);
        } catch (IllegalArgumentException e) {
            errori.put("spedizione", "Scegli il tipo di spedizione.");
            return Spedizione.Tipo.STANDARD;
        }
    }

    private MetodoPagamento leggiMetodo(HttpServletRequest request, Utente utente,
                                        Map<String, String> valori, Map<String, String> errori) throws SQLException {
        String scelta = Validator.clean(request.getParameter("metodo"));
        valori.put("metodo", scelta);
        if (!"nuovo".equals(scelta)) {
            MetodoPagamento salvato = null;
            try {
                salvato = new MetodoPagamentoDAO().doRetrieveByKeyAndUtente(Integer.parseInt(scelta), utente.getIdUtente());
            } catch (NumberFormatException ignored) {
                // error below
            }
            if (salvato == null) {
                errori.put("metodo", "Scegli un metodo di pagamento.");
            } else if (salvato.getTipo() == MetodoPagamento.Tipo.CARTA
                    && Validator.normalizzaScadenza(salvato.getScadenza(), LocalDate.now()) == null) {
                errori.put("metodo", "La carta salvata è scaduta: scegli un altro metodo.");
            }
            return salvato;
        }

        valori.put("salva_metodo", request.getParameter("salva_metodo") != null ? "1" : "");
        return FormDati.leggiMetodo(request, utente.getIdUtente(), valori, errori);
    }

    // ------------------------------------------------------------------ order

    private static Ordine costruisciOrdine(Utente utente, Carrello carrello, Indirizzo indirizzo,
                                           Spedizione.Tipo tipo, MetodoPagamento metodo) {
        Ordine o = new Ordine();
        o.setIdUtente(utente.getIdUtente());
        o.copiaIndirizzo(indirizzo);
        java.util.List<DettaglioOrdine> righe = new java.util.ArrayList<>();
        for (CarrelloItem item : carrello.getItems()) {
            // price/VAT/name are re-read and frozen by OrdineDAO inside the transaction
            righe.add(DettaglioOrdine.fromProdotto(item.getProdotto(), item.getQuantita()));
        }
        o.setDettagli(righe);

        Spedizione s = new Spedizione();
        s.setTipo(tipo);
        o.setSpedizione(s);

        Pagamento p = new Pagamento();
        p.setMetodo(metodo.getTipo());
        p.setRiferimento(metodo.getDescrizione());
        o.setPagamento(p);
        return o;
    }

    /** Saving the address / payment method is a convenience: a failure must not hide a placed order. */
    private static void salvaDatiFacoltativi(HttpServletRequest request, Utente utente,
                                             Indirizzo indirizzo, MetodoPagamento metodo) {
        try {
            if ("nuovo".equals(request.getParameter("indirizzo")) && request.getParameter("salva_indirizzo") != null) {
                IndirizzoDAO dao = new IndirizzoDAO();
                indirizzo.setPredefinito(dao.doRetrieveByUtente(utente.getIdUtente()).isEmpty());
                dao.doSave(indirizzo);
            }
            if ("nuovo".equals(request.getParameter("metodo")) && request.getParameter("salva_metodo") != null
                    && metodo.getTipo() != MetodoPagamento.Tipo.BONIFICO) {
                MetodoPagamentoDAO dao = new MetodoPagamentoDAO();
                metodo.setPredefinito(dao.doRetrieveByUtente(utente.getIdUtente()).isEmpty());
                dao.doSave(metodo);
            }
        } catch (SQLException e) {
            LOG.log(Level.WARNING, "Order placed but address/payment method not saved", e);
        }
    }
}
