package it.unisa.iron.control.account;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import it.unisa.iron.model.Indirizzo;
import it.unisa.iron.model.MetodoPagamento;
import it.unisa.iron.model.util.Validator;

/**
 * Reads and validates the "address" and "payment method" form fields.
 * Shared by CheckoutServlet and ProfiloServlet, so both apply the same rules.
 * Typed values go in valori (to refill the form), messages in errori (one per field).
 */
final class FormDati {

    private FormDati() {
    }

    /** Fields ind_nome, ind_cognome, ind_via, ind_civico, ind_cap, ind_citta, ind_provincia, ind_cellulare. */
    static Indirizzo leggiIndirizzo(HttpServletRequest request, int idUtente,
                                    Map<String, String> valori, Map<String, String> errori) {
        Indirizzo i = new Indirizzo();
        i.setIdUtente(idUtente);
        i.setNome(campo(request, valori, "ind_nome"));
        i.setCognome(campo(request, valori, "ind_cognome"));
        i.setVia(campo(request, valori, "ind_via"));
        i.setNumeroCivico(campo(request, valori, "ind_civico"));
        i.setCap(campo(request, valori, "ind_cap"));
        i.setCitta(campo(request, valori, "ind_citta"));
        i.setProvincia(campo(request, valori, "ind_provincia").toUpperCase(Locale.ROOT));
        i.setCellulare(campo(request, valori, "ind_cellulare"));
        valori.put("ind_provincia", i.getProvincia());

        if (!Validator.isNome(i.getNome())) errori.put("ind_nome", "Inserisci il nome del destinatario.");
        if (!Validator.isNome(i.getCognome())) errori.put("ind_cognome", "Inserisci il cognome del destinatario.");
        if (!Validator.matches(Validator.VIA, i.getVia())) errori.put("ind_via", "Inserisci la via.");
        if (!Validator.matches(Validator.CIVICO, i.getNumeroCivico())) errori.put("ind_civico", "Civico non valido (es. 12, 12B, 12/3).");
        if (!Validator.matches(Validator.CAP, i.getCap())) errori.put("ind_cap", "Il CAP è di 5 cifre.");
        if (!Validator.matches(Validator.CITTA, i.getCitta())) errori.put("ind_citta", "Inserisci la città.");
        if (!Validator.matches(Validator.PROVINCIA, i.getProvincia())) errori.put("ind_provincia", "Sigla di 2 lettere (es. SA).");
        if (!Validator.matches(Validator.CELLULARE, i.getCellulare())) errori.put("ind_cellulare", "Numero di telefono non valido.");
        return i;
    }

    /**
     * Fields pag_tipo (CARTA | PAYPAL | BONIFICO); for CARTA carta_titolare,
     * carta_numero, carta_scadenza, carta_cvv; for PAYPAL paypal_email.
     * The card number and CVV are validated but never put in valori (not shown
     * back) and never stored: only the last 4 digits are kept.
     */
    static MetodoPagamento leggiMetodo(HttpServletRequest request, int idUtente,
                                       Map<String, String> valori, Map<String, String> errori) {
        MetodoPagamento m = new MetodoPagamento();
        m.setIdUtente(idUtente);
        String tipo = campo(request, valori, "pag_tipo");
        try {
            m.setTipo(MetodoPagamento.Tipo.valueOf(tipo));
        } catch (IllegalArgumentException e) {
            errori.put("pag_tipo", "Scegli un metodo di pagamento.");
            return m;
        }
        switch (m.getTipo()) {
            case CARTA:
                String titolare = campo(request, valori, "carta_titolare");
                String numero = Validator.soloCifre(request.getParameter("carta_numero"));
                String scadenza = Validator.normalizzaScadenza(campo(request, valori, "carta_scadenza"), LocalDate.now());
                String cvv = Validator.clean(request.getParameter("carta_cvv"));
                if (!Validator.matches(Validator.TITOLARE, titolare)) errori.put("carta_titolare", "Inserisci il titolare della carta.");
                if (!Validator.isNumeroCarta(numero)) errori.put("carta_numero", "Numero di carta non valido.");
                if (scadenza == null) errori.put("carta_scadenza", "Scadenza non valida o carta scaduta (MM/AAAA).");
                if (!Validator.matches(Validator.CVV, cvv)) errori.put("carta_cvv", "Il CVV è di 3 o 4 cifre.");
                m.setTitolare(titolare);
                m.setUltimeCifre(numero.length() >= 4 ? numero.substring(numero.length() - 4) : null);
                m.setScadenza(scadenza);
                break;
            case PAYPAL:
                String email = Validator.cleanEmail(request.getParameter("paypal_email"));
                valori.put("paypal_email", email);
                if (!Validator.isEmail(email)) errori.put("paypal_email", "Inserisci l'email del tuo conto PayPal.");
                m.setEmailPaypal(email);
                break;
            default:
                // BONIFICO: nothing to collect
                break;
        }
        return m;
    }

    static String campo(HttpServletRequest request, Map<String, String> valori, String nome) {
        String v = Validator.clean(request.getParameter(nome));
        valori.put(nome, v);
        return v;
    }
}
