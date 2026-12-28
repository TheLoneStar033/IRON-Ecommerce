package it.unisa.iron.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * Table spedizione (1:1 with ordine, key = id_ordine).
 * Also holds the shipping rules, so the checkout page and the order
 * transaction compute exactly the same cost.
 */
public class Spedizione implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Tipo {
        STANDARD("Standard", 5), EXPRESS("Express", 2);

        private final String etichetta;
        private final int giorniLavorativi;

        Tipo(String etichetta, int giorniLavorativi) {
            this.etichetta = etichetta;
            this.giorniLavorativi = giorniLavorativi;
        }

        public String getEtichetta() { return etichetta; }
        public int getGiorniLavorativi() { return giorniLavorativi; }
    }

    /** Standard shipping is free from this order subtotal (VAT included). */
    public static final BigDecimal SOGLIA_GRATUITA = new BigDecimal("99.00");
    public static final BigDecimal COSTO_STANDARD = new BigDecimal("4.90");
    public static final BigDecimal COSTO_EXPRESS = new BigDecimal("9.90");

    private int idOrdine;
    private Tipo tipo = Tipo.STANDARD;
    private BigDecimal spese = BigDecimal.ZERO;
    private LocalDate consegnaStimata;

    public Spedizione() {
    }

    /** Shipping cost (VAT included) for a given products subtotal. */
    public static BigDecimal calcolaSpese(Tipo tipo, BigDecimal subtotale) {
        if (tipo == Tipo.EXPRESS) {
            return COSTO_EXPRESS;
        }
        return subtotale.compareTo(SOGLIA_GRATUITA) >= 0 ? BigDecimal.ZERO.setScale(2) : COSTO_STANDARD;
    }

    /** Estimated delivery: N working days after the order date (weekends skipped). */
    public static LocalDate stimaConsegna(Tipo tipo, LocalDate dataOrdine) {
        LocalDate d = dataOrdine;
        int restanti = tipo.getGiorniLavorativi();
        while (restanti > 0) {
            d = d.plusDays(1);
            if (d.getDayOfWeek() != DayOfWeek.SATURDAY && d.getDayOfWeek() != DayOfWeek.SUNDAY) {
                restanti--;
            }
        }
        return d;
    }

    public int getIdOrdine() { return idOrdine; }
    public void setIdOrdine(int idOrdine) { this.idOrdine = idOrdine; }

    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }

    public BigDecimal getSpese() { return spese; }
    public void setSpese(BigDecimal spese) { this.spese = spese; }

    public LocalDate getConsegnaStimata() { return consegnaStimata; }
    public void setConsegnaStimata(LocalDate consegnaStimata) { this.consegnaStimata = consegnaStimata; }
}
