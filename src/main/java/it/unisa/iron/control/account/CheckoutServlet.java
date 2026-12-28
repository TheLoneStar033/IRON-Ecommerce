package it.unisa.iron.control.account;

import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import it.unisa.iron.model.dao.IndirizzoDAO;
import it.unisa.iron.model.dao.MetodoPagamentoDAO;
import it.unisa.iron.model.dao.OrdineDAO;
import it.unisa.iron.model.util.Validator;

/**
 * Checkout (solo utenti loggati: /account/* è protetto da UserFilter).
 *
 * GET  aggiorna il carrello dal database e mostra indirizzo, spedizione e pagamento.
 * POST controlla i dati, costruisce l'ordine e lo salva con OrdineDAO.doSaveCompleto
 *      (una sola transazione). Se va bene svuota il carrello e mostra l'ordine.
 *
 * Il pagamento è simulato: della carta si salvano solo le ultime 4 cifre.
 */
@WebServlet("/account/checkout")
public class CheckoutServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "/WEB-INF/views/account/checkout.jsp";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        Carrello carrello = CarrelloServlet.getCarrello(session);
        try {
            // prezzi e scorte sempre aggiornati dal database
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
        Utente utente = (Utente) session.getAttribute(SessionKeys.UTENTE);
        Carrello carrello = CarrelloServlet.getCarrello(session);

        if (carrello.isVuoto()) {   // es. doppio invio: il primo ha già svuotato il carrello
            session.setAttribute(SessionKeys.FLASH_ERROR, "Il carrello è vuoto.");
            response.sendRedirect(ctx + "/carrello");
            return;
        }

        try {
            // se prezzi o scorte sono cambiati dall'apertura della pagina, l'utente deve ricontrollare
            if (CarrelloServlet.aggiornaDalDatabase(carrello)) {
                session.setAttribute(SessionKeys.FLASH_ERROR,
                        "Il carrello è cambiato (prezzi o disponibilità): controlla il riepilogo e conferma di nuovo.");
                response.sendRedirect(ctx + (carrello.isVuoto() ? "/carrello" : "/account/checkout"));
                return;
            }

            Map<String, String> valori = new HashMap<>();
            Map<String, String> errori = new HashMap<>();
            Indirizzo indirizzo = leggiIndirizzo(request, utente, valori, errori);
            Spedizione.Tipo tipoSpedizione = leggiTipoSpedizione(request, valori, errori);
            MetodoPagamento metodo = leggiMetodo(request, utente, valori, errori);

            if (!errori.isEmpty()) {
                request.setAttribute(SessionKeys.FORM_ERROR, "Controlla i dati evidenziati.");
                mostraForm(request, response, valori, errori);
                return;
            }

            Ordine ordine = costruisciOrdine(utente, carrello, indirizzo, tipoSpedizione, metodo);
            int idOrdine = new OrdineDAO().doSaveCompleto(ordine);

            if (idOrdine == 0) {
                // scorte finite nel frattempo: la transazione è stata annullata (rollback)
                CarrelloServlet.aggiornaDalDatabase(carrello);
                session.setAttribute(SessionKeys.FLASH_ERROR,
                        "Un prodotto non è più disponibile nella quantità richiesta: abbiamo aggiornato il carrello. "
                                + "L'ordine non è stato effettuato.");
                response.sendRedirect(ctx + "/carrello");
                return;
            }

            carrello.svuota();
            salvaDatiFacoltativi(request, utente, indirizzo, metodo);
            session.setAttribute(SessionKeys.FLASH_SUCCESS,
                    "Ordine confermato! Grazie per il tuo acquisto. Riceverai la merce entro "
                            + tipoSpedizione.getGiorniLavorativi() + " giorni lavorativi.");
            response.sendRedirect(ctx + "/account/ordine?id=" + idOrdine);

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
        try {
            List<Indirizzo> indirizzi = new IndirizzoDAO().doRetrieveByUtente(utente.getIdUtente());
            List<MetodoPagamento> metodi = new MetodoPagamentoDAO().doRetrieveByUtente(utente.getIdUtente());
            request.setAttribute("indirizzi", indirizzi);
            request.setAttribute("metodi", metodi);
            // valori proposti alla prima apertura: indirizzo e metodo predefiniti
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
        request.setAttribute("carrello", CarrelloServlet.getCarrello(session));
        request.setAttribute("valori", valori);
        request.setAttribute("errori", errori);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    /** Indirizzo salvato (scelto per id, solo se è dell'utente) oppure nuovo indirizzo dal form. */
    private Indirizzo leggiIndirizzo(HttpServletRequest request, Utente utente,
                                     Map<String, String> valori, Map<String, String> errori) throws SQLException {
        String scelta = Validator.clean(request.getParameter("indirizzo"));
        valori.put("indirizzo", scelta);
        if (!"nuovo".equals(scelta)) {
            Indirizzo salvato = null;
            try {
                salvato = new IndirizzoDAO().doRetrieveByKeyAndUtente(Integer.parseInt(scelta), utente.getIdUtente());
            } catch (NumberFormatException ignored) {
                // id non numerico: errore qui sotto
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

    /** Metodo salvato (scelto per id, solo se è dell'utente) oppure nuovo metodo dal form. */
    private MetodoPagamento leggiMetodo(HttpServletRequest request, Utente utente,
                                        Map<String, String> valori, Map<String, String> errori) throws SQLException {
        String scelta = Validator.clean(request.getParameter("metodo"));
        valori.put("metodo", scelta);
        if (!"nuovo".equals(scelta)) {
            MetodoPagamento salvato = null;
            try {
                salvato = new MetodoPagamentoDAO().doRetrieveByKeyAndUtente(Integer.parseInt(scelta), utente.getIdUtente());
            } catch (NumberFormatException ignored) {
                // id non numerico: errore qui sotto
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

    // ------------------------------------------------------------------ ordine

    /**
     * Costruisce l'ordine dal carrello: righe con nome, prezzo e IVA del momento,
     * spese di spedizione, totale e pagamento. La DAO poi lo salva così com'è.
     */
    private static Ordine costruisciOrdine(Utente utente, Carrello carrello, Indirizzo indirizzo,
                                           Spedizione.Tipo tipo, MetodoPagamento metodo) {
        LocalDateTime adesso = LocalDateTime.now();
        Ordine o = new Ordine();
        o.setIdUtente(utente.getIdUtente());
        o.setDataOrdine(adesso);
        o.copiaIndirizzo(indirizzo);

        List<DettaglioOrdine> righe = new ArrayList<>();
        for (CarrelloItem item : carrello.getItems()) {
            righe.add(DettaglioOrdine.fromProdotto(item.getProdotto(), item.getQuantita()));
        }
        o.setDettagli(righe);

        BigDecimal subtotale = carrello.getTotale();
        Spedizione s = new Spedizione();
        s.setTipo(tipo);
        s.setSpese(Spedizione.calcolaSpese(tipo, subtotale));
        s.setConsegnaStimata(Spedizione.stimaConsegna(tipo, adesso.toLocalDate()));
        o.setSpedizione(s);
        o.setTotale(subtotale.add(s.getSpese()));

        Pagamento p = new Pagamento();
        p.setMetodo(metodo.getTipo());
        p.setRiferimento(metodo.getDescrizione());
        p.setImporto(o.getTotale());
        p.setDataPagamento(adesso);
        o.setPagamento(p);
        return o;
    }

    /** Se l'utente l'ha chiesto, salva il nuovo indirizzo / metodo per i prossimi acquisti. */
    private static void salvaDatiFacoltativi(HttpServletRequest request, Utente utente,
                                             Indirizzo indirizzo, MetodoPagamento metodo) throws SQLException {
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
    }
}
