package it.unisa.iron.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Session shopping cart (works for guests too). Keyed by product id, keeps
 * insertion order. Quantities never exceed the product's stock or MAX_QUANTITA.
 * Prices shown come from the Prodotto copy held here, refreshed from the DB by
 * CarrelloServlet (aggiornaProdotto); they are frozen into DettaglioOrdine only
 * at checkout.
 */
public class Carrello implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Upper limit per line, whatever the stock. */
    public static final int MAX_QUANTITA = 99;

    private final LinkedHashMap<Integer, CarrelloItem> items = new LinkedHashMap<>();

    /**
     * Adds quantita pieces, capped to the stock.
     *
     * @return the quantity actually added (0 if nothing could be added)
     */
    public synchronized int aggiungi(Prodotto prodotto, int quantita) {
        if (quantita <= 0) {
            return 0;
        }
        CarrelloItem item = items.get(prodotto.getIdProdotto());
        int attuale = (item == null) ? 0 : item.getQuantita();
        int nuova = Math.min(attuale + quantita, limite(prodotto));
        if (nuova <= attuale) {
            return 0;
        }
        if (item == null) {
            items.put(prodotto.getIdProdotto(), new CarrelloItem(prodotto, nuova));
        } else {
            item.setProdotto(prodotto);
            item.setQuantita(nuova);
        }
        return nuova - attuale;
    }

    /**
     * Sets the quantity (capped to the stock); 0 or less removes the product.
     *
     * @return the quantity actually set (0 = removed)
     */
    public synchronized int setQuantita(int idProdotto, int quantita) {
        CarrelloItem item = items.get(idProdotto);
        if (item == null) {
            return 0;
        }
        int nuova = Math.min(quantita, limite(item.getProdotto()));
        if (nuova <= 0) {
            items.remove(idProdotto);
            return 0;
        }
        item.setQuantita(nuova);
        return nuova;
    }

    /**
     * Replaces the stored product data with fresh data from the DB and caps
     * the quantity to the new stock.
     *
     * @return false if the line had to be removed (out of stock)
     */
    public synchronized boolean aggiornaProdotto(Prodotto fresco) {
        CarrelloItem item = items.get(fresco.getIdProdotto());
        if (item == null) {
            return true;
        }
        item.setProdotto(fresco);
        return setQuantita(fresco.getIdProdotto(), item.getQuantita()) > 0;
    }

    public synchronized void rimuovi(int idProdotto) {
        items.remove(idProdotto);
    }

    public synchronized void svuota() {
        items.clear();
    }

    public synchronized boolean contiene(int idProdotto) {
        return items.containsKey(idProdotto);
    }

    public synchronized int getQuantita(int idProdotto) {
        CarrelloItem item = items.get(idProdotto);
        return item == null ? 0 : item.getQuantita();
    }

    public synchronized List<CarrelloItem> getItems() {
        return new ArrayList<>(items.values());
    }

    public synchronized boolean isVuoto() {
        return items.isEmpty();
    }

    public synchronized int getNumeroArticoli() {
        int n = 0;
        for (CarrelloItem i : items.values()) {
            n += i.getQuantita();
        }
        return n;
    }

    /** Total including VAT. */
    public synchronized BigDecimal getTotale() {
        BigDecimal tot = BigDecimal.ZERO;
        for (CarrelloItem i : items.values()) {
            tot = tot.add(i.getTotale());
        }
        return tot;
    }

    /** VAT included in the total. */
    public synchronized BigDecimal getTotaleIva() {
        BigDecimal iva = BigDecimal.ZERO;
        for (CarrelloItem i : items.values()) {
            BigDecimal ivaUnitaria = i.getProdotto().getPrezzoIvato().subtract(i.getProdotto().getPrezzo());
            iva = iva.add(ivaUnitaria.multiply(BigDecimal.valueOf(i.getQuantita())));
        }
        return iva;
    }

    private static int limite(Prodotto p) {
        return Math.min(Math.max(p.getDisponibilita(), 0), MAX_QUANTITA);
    }

    /** A cart line. */
    public static class CarrelloItem implements Serializable {

        private static final long serialVersionUID = 1L;

        private Prodotto prodotto;
        private int quantita;

        public CarrelloItem(Prodotto prodotto, int quantita) {
            this.prodotto = prodotto;
            this.quantita = quantita;
        }

        public Prodotto getProdotto() { return prodotto; }
        void setProdotto(Prodotto prodotto) { this.prodotto = prodotto; }

        public int getQuantita() { return quantita; }
        void setQuantita(int quantita) { this.quantita = quantita; }

        /** Line total including VAT. */
        public BigDecimal getTotale() {
            return prodotto.getPrezzoIvato().multiply(BigDecimal.valueOf(quantita));
        }
    }
}
