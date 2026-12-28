package it.unisa.iron.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Table ordine, with the shipping-address snapshot taken at checkout. */
public class Ordine implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Order life cycle. Allowed changes:
     *   IN_ELABORAZIONE -> SPEDITO | ANNULLATO
     *   SPEDITO         -> CONSEGNATO
     *   CONSEGNATO, ANNULLATO: final
     */
    public enum Stato {
        IN_ELABORAZIONE, SPEDITO, CONSEGNATO, ANNULLATO;

        public boolean puoPassareA(Stato nuovo) {
            switch (this) {
                case IN_ELABORAZIONE: return nuovo == SPEDITO || nuovo == ANNULLATO;
                case SPEDITO: return nuovo == CONSEGNATO;
                default: return false;
            }
        }
    }

    private int idOrdine;
    private int idUtente;
    private LocalDateTime dataOrdine;
    private Stato stato = Stato.IN_ELABORAZIONE;
    private BigDecimal totale = BigDecimal.ZERO;

    private String spedNome;
    private String spedCognome;
    private String spedVia;
    private String spedCivico;
    private String spedCap;
    private String spedCitta;
    private String spedProvincia;
    private String spedCellulare;

    private ArrayList<DettaglioOrdine> dettagli = new ArrayList<>();
    private Spedizione spedizione;
    private Pagamento pagamento;
    /** Filled by list queries, which do not load the lines. */
    private int numeroArticoli;

    /** Customer account data (read-only, joined from utente): for the admin pages. */
    private String clienteNome;
    private String clienteCognome;
    private String clienteEmail;

    public Ordine() {
    }

    public String getClienteNome() { return clienteNome; }
    public void setClienteNome(String clienteNome) { this.clienteNome = clienteNome; }

    public String getClienteCognome() { return clienteCognome; }
    public void setClienteCognome(String clienteCognome) { this.clienteCognome = clienteCognome; }

    public String getClienteEmail() { return clienteEmail; }
    public void setClienteEmail(String clienteEmail) { this.clienteEmail = clienteEmail; }

    // ------------------------------------------------------------ totals

    /** Products total, VAT included (shipping excluded). */
    public BigDecimal getSubtotale() {
        BigDecimal t = BigDecimal.ZERO;
        for (DettaglioOrdine d : dettagli) {
            t = t.add(d.getTotale());
        }
        return t;
    }

    public BigDecimal getTotaleImponibile() {
        BigDecimal t = BigDecimal.ZERO;
        for (DettaglioOrdine d : dettagli) {
            t = t.add(d.getImponibile());
        }
        return t;
    }

    public BigDecimal getTotaleIva() {
        BigDecimal t = BigDecimal.ZERO;
        for (DettaglioOrdine d : dettagli) {
            t = t.add(d.getImportoIva());
        }
        return t;
    }

    /**
     * VAT summary for the invoice: rate -> {taxable amount, VAT amount},
     * ordered by rate.
     */
    public Map<BigDecimal, BigDecimal[]> getRiepilogoIva() {
        Map<BigDecimal, BigDecimal[]> m = new TreeMap<>();
        for (DettaglioOrdine d : dettagli) {
            BigDecimal aliquota = d.getIva().setScale(2, RoundingMode.HALF_UP);
            BigDecimal[] v = m.get(aliquota);
            if (v == null) {
                v = new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO};
                m.put(aliquota, v);
            }
            v[0] = v[0].add(d.getImponibile());
            v[1] = v[1].add(d.getImportoIva());
        }
        return m;
    }

    public int getNumeroArticoli() {
        if (dettagli.isEmpty()) {
            return numeroArticoli;
        }
        int n = 0;
        for (DettaglioOrdine d : dettagli) {
            n += d.getQuantita();
        }
        return n;
    }

    public void setNumeroArticoli(int numeroArticoli) { this.numeroArticoli = numeroArticoli; }

    /** Invoice number shown to the customer, e.g. "IRON-2026-000042". */
    public String getNumeroFattura() {
        int anno = dataOrdine == null ? LocalDateTime.now().getYear() : dataOrdine.getYear();
        return String.format("IRON-%d-%06d", anno, idOrdine);
    }

    /** Copies a saved address into the order snapshot fields. */
    public void copiaIndirizzo(Indirizzo i) {
        this.spedNome = i.getNome();
        this.spedCognome = i.getCognome();
        this.spedVia = i.getVia();
        this.spedCivico = i.getNumeroCivico();
        this.spedCap = i.getCap();
        this.spedCitta = i.getCitta();
        this.spedProvincia = i.getProvincia();
        this.spedCellulare = i.getCellulare();
    }

    public int getIdOrdine() { return idOrdine; }
    public void setIdOrdine(int idOrdine) { this.idOrdine = idOrdine; }

    public int getIdUtente() { return idUtente; }
    public void setIdUtente(int idUtente) { this.idUtente = idUtente; }

    public LocalDateTime getDataOrdine() { return dataOrdine; }
    public void setDataOrdine(LocalDateTime dataOrdine) { this.dataOrdine = dataOrdine; }

    public Stato getStato() { return stato; }
    public void setStato(Stato stato) { this.stato = stato; }

    public BigDecimal getTotale() { return totale; }
    public void setTotale(BigDecimal totale) { this.totale = totale; }

    public String getSpedNome() { return spedNome; }
    public void setSpedNome(String spedNome) { this.spedNome = spedNome; }

    public String getSpedCognome() { return spedCognome; }
    public void setSpedCognome(String spedCognome) { this.spedCognome = spedCognome; }

    public String getSpedVia() { return spedVia; }
    public void setSpedVia(String spedVia) { this.spedVia = spedVia; }

    public String getSpedCivico() { return spedCivico; }
    public void setSpedCivico(String spedCivico) { this.spedCivico = spedCivico; }

    public String getSpedCap() { return spedCap; }
    public void setSpedCap(String spedCap) { this.spedCap = spedCap; }

    public String getSpedCitta() { return spedCitta; }
    public void setSpedCitta(String spedCitta) { this.spedCitta = spedCitta; }

    public String getSpedProvincia() { return spedProvincia; }
    public void setSpedProvincia(String spedProvincia) { this.spedProvincia = spedProvincia; }

    public String getSpedCellulare() { return spedCellulare; }
    public void setSpedCellulare(String spedCellulare) { this.spedCellulare = spedCellulare; }

    public List<DettaglioOrdine> getDettagli() { return dettagli; }
    public void setDettagli(List<DettaglioOrdine> dettagli) { this.dettagli = new ArrayList<>(dettagli); }

    public Spedizione getSpedizione() { return spedizione; }
    public void setSpedizione(Spedizione spedizione) { this.spedizione = spedizione; }

    public Pagamento getPagamento() { return pagamento; }
    public void setPagamento(Pagamento pagamento) { this.pagamento = pagamento; }
}
