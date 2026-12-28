package it.unisa.iron.model.dao;

/**
 * Business reason why an order could not be placed. When it is thrown,
 * OrdineDAO has already rolled back the transaction: nothing was saved.
 */
public class CheckoutException extends Exception {

    private static final long serialVersionUID = 1L;

    public enum Motivo {
        /** A product was deleted or no longer exists. */
        PRODOTTO_NON_DISPONIBILE,
        /** Not enough stock for the requested quantity. */
        SCORTE_INSUFFICIENTI,
        /** The total computed now differs from the one the user confirmed. */
        PREZZI_CAMBIATI
    }

    private final Motivo motivo;
    private final String nomeProdotto;

    public CheckoutException(Motivo motivo, String nomeProdotto) {
        super(motivo + (nomeProdotto == null ? "" : ": " + nomeProdotto));
        this.motivo = motivo;
        this.nomeProdotto = nomeProdotto;
    }

    public Motivo getMotivo() { return motivo; }
    public String getNomeProdotto() { return nomeProdotto; }
}
