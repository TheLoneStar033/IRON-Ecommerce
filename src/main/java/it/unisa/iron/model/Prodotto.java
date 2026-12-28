package it.unisa.iron.model;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Table prodotto. prezzo is the net price (imponibile), iva the current VAT %.
 * eliminato = soft delete flag (is_deleted): deleted products stay in the DB
 * so past orders keep a valid foreign key.
 */
public class Prodotto implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final BigDecimal CENTO = BigDecimal.valueOf(100);

    private int idProdotto;
    private Integer idCategoria;
    private String nome;
    private String descrizione;
    private BigDecimal prezzo = BigDecimal.ZERO;
    private BigDecimal iva = new BigDecimal("22.00");
    private int disponibilita;
    private String immagine;
    private boolean eliminato;
    private LocalDateTime createdAt;

    public Prodotto() {
    }

    public int getIdProdotto() { return idProdotto; }
    public void setIdProdotto(int idProdotto) { this.idProdotto = idProdotto; }

    public Integer getIdCategoria() { return idCategoria; }
    public void setIdCategoria(Integer idCategoria) { this.idCategoria = idCategoria; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getDescrizione() { return descrizione; }
    public void setDescrizione(String descrizione) { this.descrizione = descrizione; }

    public BigDecimal getPrezzo() { return prezzo; }
    public void setPrezzo(BigDecimal prezzo) { this.prezzo = prezzo; }

    public BigDecimal getIva() { return iva; }
    public void setIva(BigDecimal iva) { this.iva = iva; }

    public int getDisponibilita() { return disponibilita; }
    public void setDisponibilita(int disponibilita) { this.disponibilita = disponibilita; }

    public String getImmagine() { return immagine; }
    public void setImmagine(String immagine) { this.immagine = immagine; }

    public boolean isEliminato() { return eliminato; }
    public void setEliminato(boolean eliminato) { this.eliminato = eliminato; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** Price including VAT, rounded to cents. */
    public BigDecimal getPrezzoIvato() {
        return prezzo.add(prezzo.multiply(iva).divide(CENTO, 2, RoundingMode.HALF_UP))
                .setScale(2, RoundingMode.HALF_UP);
    }
}
