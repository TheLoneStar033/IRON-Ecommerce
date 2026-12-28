package it.unisa.iron.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Table dettaglio_ordine. nomeProdotto, prezzoUnitario (net) and iva are
 * snapshots taken at purchase time: later price/VAT changes never alter invoices.
 */
public class DettaglioOrdine implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final BigDecimal CENTO = BigDecimal.valueOf(100);

    private int idDettaglio;
    private int idOrdine;
    private int idProdotto;
    private String nomeProdotto;
    private int quantita;
    private BigDecimal prezzoUnitario = BigDecimal.ZERO;
    private BigDecimal iva = BigDecimal.ZERO;

    public DettaglioOrdine() {
    }

    /** Builds an order line from a cart item, freezing the current name, price and VAT. */
    public static DettaglioOrdine fromProdotto(Prodotto p, int quantita) {
        DettaglioOrdine d = new DettaglioOrdine();
        d.idProdotto = p.getIdProdotto();
        d.nomeProdotto = p.getNome();
        d.quantita = quantita;
        d.prezzoUnitario = p.getPrezzo();
        d.iva = p.getIva();
        return d;
    }

    public int getIdDettaglio() { return idDettaglio; }
    public void setIdDettaglio(int idDettaglio) { this.idDettaglio = idDettaglio; }

    public int getIdOrdine() { return idOrdine; }
    public void setIdOrdine(int idOrdine) { this.idOrdine = idOrdine; }

    public int getIdProdotto() { return idProdotto; }
    public void setIdProdotto(int idProdotto) { this.idProdotto = idProdotto; }

    public String getNomeProdotto() { return nomeProdotto; }
    public void setNomeProdotto(String nomeProdotto) { this.nomeProdotto = nomeProdotto; }

    public int getQuantita() { return quantita; }
    public void setQuantita(int quantita) { this.quantita = quantita; }

    public BigDecimal getPrezzoUnitario() { return prezzoUnitario; }
    public void setPrezzoUnitario(BigDecimal prezzoUnitario) { this.prezzoUnitario = prezzoUnitario; }

    public BigDecimal getIva() { return iva; }
    public void setIva(BigDecimal iva) { this.iva = iva; }

    /*
     * Rounding rule (same as Prodotto.getPrezzoIvato and the cart): the unit price
     * with VAT is rounded to cents first, then multiplied by the quantity. So the
     * total always equals what the customer saw on the product and cart pages,
     * and the VAT is derived as total - taxable amount.
     */

    /** Unit price including VAT, rounded to cents. */
    public BigDecimal getPrezzoIvatoUnitario() {
        return prezzoUnitario.add(prezzoUnitario.multiply(iva).divide(CENTO, 2, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Net line total (prezzoUnitario x quantita). */
    public BigDecimal getImponibile() {
        return prezzoUnitario.multiply(BigDecimal.valueOf(quantita)).setScale(2, RoundingMode.HALF_UP);
    }

    /** Line total including VAT. */
    public BigDecimal getTotale() {
        return getPrezzoIvatoUnitario().multiply(BigDecimal.valueOf(quantita));
    }

    /** VAT amount of the line. */
    public BigDecimal getImportoIva() {
        return getTotale().subtract(getImponibile());
    }
}
