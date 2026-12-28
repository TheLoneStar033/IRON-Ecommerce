package it.unisa.iron.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Table pagamento (1:1 with ordine): snapshot of the payment actually used. */
public class Pagamento implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idOrdine;
    private BigDecimal importo = BigDecimal.ZERO;
    private LocalDateTime dataPagamento;
    private MetodoPagamento.Tipo metodo;
    private String riferimento;

    public Pagamento() {
    }

    public int getIdOrdine() { return idOrdine; }
    public void setIdOrdine(int idOrdine) { this.idOrdine = idOrdine; }

    public BigDecimal getImporto() { return importo; }
    public void setImporto(BigDecimal importo) { this.importo = importo; }

    public LocalDateTime getDataPagamento() { return dataPagamento; }
    public void setDataPagamento(LocalDateTime dataPagamento) { this.dataPagamento = dataPagamento; }

    public MetodoPagamento.Tipo getMetodo() { return metodo; }
    public void setMetodo(MetodoPagamento.Tipo metodo) { this.metodo = metodo; }

    public String getRiferimento() { return riferimento; }
    public void setRiferimento(String riferimento) { this.riferimento = riferimento; }
}
