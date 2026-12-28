package it.unisa.iron.control.account;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import it.unisa.iron.control.SessionKeys;
import it.unisa.iron.model.Indirizzo;
import it.unisa.iron.model.MetodoPagamento;
import it.unisa.iron.model.Utente;
import it.unisa.iron.model.dao.IndirizzoDAO;
import it.unisa.iron.model.dao.MetodoPagamentoDAO;
import it.unisa.iron.model.dao.UtenteDAO;
import it.unisa.iron.model.util.PasswordUtil;
import it.unisa.iron.model.util.Validator;

/**
 * The logged user's profile (/account/* is guarded by UserFilter).
 *
 * GET  /account/profilo                 personal data, password, addresses, payment methods
 * GET  /account/profilo?indirizzo=5     same page, with address 5 loaded in the address form
 * POST action = dati | password | indirizzo_salva | indirizzo_elimina | indirizzo_predefinito
 *              | metodo_salva | metodo_elimina | metodo_predefinito
 *
 * Every address / payment-method action checks that the record belongs to the
 * logged user (a forged id from someone else's account does nothing).
 * Success -> redirect with a confirmation message; errors -> the page is shown
 * again with one inline message per field and the typed values.
 */
@WebServlet("/account/profilo")
public class ProfiloServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "/WEB-INF/views/account/profilo.jsp";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Utente u = utente(request);
        Map<String, String> valori = new HashMap<>();
        try {
            String idInd = request.getParameter("indirizzo");
            if (idInd != null) {
                Integer id = parseInt(idInd);
                Indirizzo i = id == null ? null : new IndirizzoDAO().doRetrieveByKeyAndUtente(id, u.getIdUtente());
                if (i == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                riempiIndirizzo(valori, i);
            }
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento del profilo", e);
        }
        mostra(request, response, valori, new HashMap<String, String>(), null);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        Map<String, String> valori = new HashMap<>();
        Map<String, String> errori = new HashMap<>();
        String sezione;
        try {
            if ("dati".equals(action)) {
                sezione = "dati";
                salvaDati(request, valori, errori);
            } else if ("password".equals(action)) {
                sezione = "password";
                cambiaPassword(request, errori);
            } else if ("indirizzo_salva".equals(action)) {
                sezione = "indirizzi";
                salvaIndirizzo(request, valori, errori);
            } else if ("indirizzo_elimina".equals(action) || "indirizzo_predefinito".equals(action)) {
                sezione = "indirizzi";
                gestisciIndirizzo(request, action);
            } else if ("metodo_salva".equals(action)) {
                sezione = "pagamenti";
                salvaMetodo(request, valori, errori);
            } else if ("metodo_elimina".equals(action) || "metodo_predefinito".equals(action)) {
                sezione = "pagamenti";
                gestisciMetodo(request, action);
            } else {
                flash(request, SessionKeys.FLASH_ERROR, "Operazione non valida.");
                sezione = "dati";
            }
        } catch (SQLException e) {
            throw new ServletException("Errore durante il salvataggio del profilo", e);
        }

        if (!errori.isEmpty()) {
            request.setAttribute(SessionKeys.FORM_ERROR, "Controlla i campi evidenziati: le modifiche non sono state salvate.");
            mostra(request, response, valori, errori, sezione);
            return;
        }
        response.sendRedirect(request.getContextPath() + "/account/profilo#" + sezione);
    }

    // ------------------------------------------------------------------ personal data

    private void salvaDati(HttpServletRequest request, Map<String, String> valori, Map<String, String> errori)
            throws SQLException {
        Utente sessione = utente(request);
        String nome = FormDati.campo(request, valori, "nome");
        String cognome = FormDati.campo(request, valori, "cognome");
        String username = FormDati.campo(request, valori, "username");
        String email = Validator.cleanEmail(request.getParameter("email"));
        valori.put("email", email);

        if (!Validator.isNome(nome)) errori.put("nome", "Inserisci un nome valido (solo lettere, max 80 caratteri).");
        if (!Validator.isNome(cognome)) errori.put("cognome", "Inserisci un cognome valido (solo lettere, max 80 caratteri).");
        if (!Validator.isUsername(username)) errori.put("username", "Da 3 a 50 caratteri: lettere, numeri, punto o trattino basso.");
        if (!Validator.isEmail(email)) errori.put("email", "Inserisci un indirizzo email valido.");

        UtenteDAO dao = new UtenteDAO();
        if (!errori.containsKey("email") && !email.equalsIgnoreCase(sessione.getEmail()) && dao.isEmailRegistrata(email)) {
            errori.put("email", "Questa email è già usata da un altro account.");
        }
        if (!errori.containsKey("username") && !username.equalsIgnoreCase(sessione.getUsername()) && dao.isUsernameRegistrato(username)) {
            errori.put("username", "Questo username è già in uso.");
        }
        if (!errori.isEmpty()) {
            return;
        }

        Utente u = new Utente();
        u.setIdUtente(sessione.getIdUtente());
        u.setNome(nome);
        u.setCognome(cognome);
        u.setUsername(username);
        u.setEmail(email);
        try {
            dao.doSaveOrUpdate(u);
        } catch (SQLIntegrityConstraintViolationException e) {   // taken in the meantime
            errori.put("email", "Email o username già usati da un altro account.");
            return;
        }
        // keep the session bean in step (the header greets the user by name)
        sessione.setNome(nome);
        sessione.setCognome(cognome);
        sessione.setUsername(username);
        sessione.setEmail(email);
        flash(request, SessionKeys.FLASH_SUCCESS, "Dati personali aggiornati.");
    }

    private void cambiaPassword(HttpServletRequest request, Map<String, String> errori) throws SQLException {
        Utente sessione = utente(request);
        String attuale = request.getParameter("password_attuale");
        String nuova = request.getParameter("password_nuova");
        String conferma = request.getParameter("password_conferma");

        UtenteDAO dao = new UtenteDAO();
        Utente db = dao.doRetrieveByKey(sessione.getIdUtente());   // includes hash and salt
        if (db == null || !PasswordUtil.verify(attuale, db.getPasswordSalt(), db.getPasswordHash())) {
            errori.put("password_attuale", "La password attuale non è corretta.");
        }
        if (!Validator.isPassword(nuova)) {
            errori.put("password_nuova", "Almeno 8 caratteri, con almeno una lettera e un numero.");
        } else if (nuova.equals(attuale)) {
            errori.put("password_nuova", "La nuova password deve essere diversa da quella attuale.");
        }
        if (nuova == null || !nuova.equals(conferma)) {
            errori.put("password_conferma", "Le password non coincidono.");
        }
        if (!errori.isEmpty()) {
            return;
        }
        String salt = PasswordUtil.newSalt();
        dao.doUpdatePassword(sessione.getIdUtente(), PasswordUtil.hash(nuova, salt), salt);
        request.changeSessionId();   // credentials changed -> new session id
        flash(request, SessionKeys.FLASH_SUCCESS, "Password modificata.");
    }

    // ------------------------------------------------------------------ addresses

    private void salvaIndirizzo(HttpServletRequest request, Map<String, String> valori, Map<String, String> errori)
            throws SQLException {
        Utente u = utente(request);
        IndirizzoDAO dao = new IndirizzoDAO();
        String idParam = request.getParameter("id_indirizzo");
        Integer id = (idParam == null || idParam.isEmpty()) ? null : parseInt(idParam);
        if (idParam != null && !idParam.isEmpty()
                && (id == null || dao.doRetrieveByKeyAndUtente(id, u.getIdUtente()) == null)) {
            flash(request, SessionKeys.FLASH_ERROR, "Indirizzo non trovato.");
            return;
        }
        Indirizzo i = FormDati.leggiIndirizzo(request, u.getIdUtente(), valori, errori);
        boolean predefinito = request.getParameter("predefinito") != null;
        valori.put("id_indirizzo", id == null ? "" : String.valueOf(id));
        valori.put("predefinito", predefinito ? "1" : "");
        if (!errori.isEmpty()) {
            return;
        }
        List<Indirizzo> esistenti = dao.doRetrieveByUtente(u.getIdUtente());
        if (id != null) {
            i.setIdIndirizzo(id);
            i.setPredefinito(isPredefinito(esistenti, id));
        }
        dao.doSaveOrUpdate(i);
        if (predefinito || esistenti.isEmpty()) {
            dao.doSetPredefinito(i.getIdIndirizzo(), u.getIdUtente());
        }
        flash(request, SessionKeys.FLASH_SUCCESS, id == null ? "Indirizzo aggiunto." : "Indirizzo aggiornato.");
    }

    private void gestisciIndirizzo(HttpServletRequest request, String action) throws SQLException {
        Utente u = utente(request);
        IndirizzoDAO dao = new IndirizzoDAO();
        Integer id = parseInt(request.getParameter("id_indirizzo"));
        Indirizzo i = id == null ? null : dao.doRetrieveByKeyAndUtente(id, u.getIdUtente());
        if (i == null) {
            flash(request, SessionKeys.FLASH_ERROR, "Indirizzo non trovato.");
            return;
        }
        if ("indirizzo_predefinito".equals(action)) {
            dao.doSetPredefinito(id, u.getIdUtente());
            flash(request, SessionKeys.FLASH_SUCCESS, "Indirizzo predefinito aggiornato.");
            return;
        }
        dao.doDeleteForUtente(id, u.getIdUtente());   // orders keep their own copy of the address
        if (i.isPredefinito()) {
            List<Indirizzo> restanti = dao.doRetrieveByUtente(u.getIdUtente());
            if (!restanti.isEmpty()) {
                dao.doSetPredefinito(restanti.get(0).getIdIndirizzo(), u.getIdUtente());
            }
        }
        flash(request, SessionKeys.FLASH_SUCCESS, "Indirizzo eliminato.");
    }

    // ------------------------------------------------------------------ payment methods

    private void salvaMetodo(HttpServletRequest request, Map<String, String> valori, Map<String, String> errori)
            throws SQLException {
        Utente u = utente(request);
        MetodoPagamento m = FormDati.leggiMetodo(request, u.getIdUtente(), valori, errori);
        boolean predefinito = request.getParameter("predefinito_metodo") != null;
        valori.put("predefinito_metodo", predefinito ? "1" : "");
        if (m.getTipo() == MetodoPagamento.Tipo.BONIFICO) {
            errori.put("pag_tipo", "Il bonifico non si salva: si sceglie al momento dell'ordine.");
        }
        if (!errori.isEmpty()) {
            return;
        }
        MetodoPagamentoDAO dao = new MetodoPagamentoDAO();
        boolean primo = dao.doRetrieveByUtente(u.getIdUtente()).isEmpty();
        dao.doSave(m);
        if (predefinito || primo) {
            dao.doSetPredefinito(m.getIdMetodo(), u.getIdUtente());
        }
        flash(request, SessionKeys.FLASH_SUCCESS, "Metodo di pagamento aggiunto: " + m.getDescrizione() + ".");
    }

    private void gestisciMetodo(HttpServletRequest request, String action) throws SQLException {
        Utente u = utente(request);
        MetodoPagamentoDAO dao = new MetodoPagamentoDAO();
        Integer id = parseInt(request.getParameter("id_metodo"));
        MetodoPagamento m = id == null ? null : dao.doRetrieveByKeyAndUtente(id, u.getIdUtente());
        if (m == null) {
            flash(request, SessionKeys.FLASH_ERROR, "Metodo di pagamento non trovato.");
            return;
        }
        if ("metodo_predefinito".equals(action)) {
            dao.doSetPredefinito(id, u.getIdUtente());
            flash(request, SessionKeys.FLASH_SUCCESS, "Metodo predefinito aggiornato.");
            return;
        }
        dao.doDeleteForUtente(id, u.getIdUtente());   // orders keep their own payment record
        if (m.isPredefinito()) {
            List<MetodoPagamento> restanti = dao.doRetrieveByUtente(u.getIdUtente());
            if (!restanti.isEmpty()) {
                dao.doSetPredefinito(restanti.get(0).getIdMetodo(), u.getIdUtente());
            }
        }
        flash(request, SessionKeys.FLASH_SUCCESS, "Metodo di pagamento eliminato.");
    }

    // ------------------------------------------------------------------ helpers

    private void mostra(HttpServletRequest request, HttpServletResponse response, Map<String, String> valori,
                        Map<String, String> errori, String sezioneErrore) throws ServletException, IOException {
        Utente u = utente(request);
        try {
            request.setAttribute("indirizzi", new IndirizzoDAO().doRetrieveByUtente(u.getIdUtente()));
            request.setAttribute("metodi", new MetodoPagamentoDAO().doRetrieveByUtente(u.getIdUtente()));
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento del profilo", e);
        }
        // personal-data form: typed values after an error, otherwise the current ones
        if (!"dati".equals(sezioneErrore)) {
            valori.put("nome", u.getNome());
            valori.put("cognome", u.getCognome());
            valori.put("username", u.getUsername());
            valori.put("email", u.getEmail());
        }
        if (!valori.containsKey("ind_nome") && !"indirizzi".equals(sezioneErrore)) {
            valori.put("ind_nome", u.getNome());
            valori.put("ind_cognome", u.getCognome());
        }
        request.setAttribute("valori", valori);
        request.setAttribute("errori", errori);
        request.setAttribute("sezioneErrore", sezioneErrore);
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    private static void riempiIndirizzo(Map<String, String> v, Indirizzo i) {
        v.put("id_indirizzo", String.valueOf(i.getIdIndirizzo()));
        v.put("ind_nome", i.getNome());
        v.put("ind_cognome", i.getCognome());
        v.put("ind_via", i.getVia());
        v.put("ind_civico", i.getNumeroCivico());
        v.put("ind_cap", i.getCap());
        v.put("ind_citta", i.getCitta());
        v.put("ind_provincia", i.getProvincia());
        v.put("ind_cellulare", i.getCellulare());
        v.put("predefinito", i.isPredefinito() ? "1" : "");
    }

    private static boolean isPredefinito(List<Indirizzo> l, int id) {
        for (Indirizzo i : l) {
            if (i.getIdIndirizzo() == id) {
                return i.isPredefinito();
            }
        }
        return false;
    }

    private static Utente utente(HttpServletRequest request) {
        return (Utente) request.getSession().getAttribute(SessionKeys.UTENTE);
    }

    private static void flash(HttpServletRequest request, String key, String msg) {
        HttpSession s = request.getSession();
        s.setAttribute(key, msg);
    }

    private static Integer parseInt(String s) {
        try {
            return s == null ? null : Integer.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
