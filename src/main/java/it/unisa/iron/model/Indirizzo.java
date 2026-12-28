package it.unisa.iron.model;

import java.io.Serializable;

/** Table indirizzo (a user's saved shipping address). */
public class Indirizzo implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idIndirizzo;
    private int idUtente;
    private String nome;
    private String cognome;
    private String via;
    private String numeroCivico;
    private String cap;
    private String citta;
    private String provincia;
    private String cellulare;
    private boolean predefinito;

    public Indirizzo() {
    }

    public int getIdIndirizzo() { return idIndirizzo; }
    public void setIdIndirizzo(int idIndirizzo) { this.idIndirizzo = idIndirizzo; }

    public int getIdUtente() { return idUtente; }
    public void setIdUtente(int idUtente) { this.idUtente = idUtente; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCognome() { return cognome; }
    public void setCognome(String cognome) { this.cognome = cognome; }

    public String getVia() { return via; }
    public void setVia(String via) { this.via = via; }

    public String getNumeroCivico() { return numeroCivico; }
    public void setNumeroCivico(String numeroCivico) { this.numeroCivico = numeroCivico; }

    public String getCap() { return cap; }
    public void setCap(String cap) { this.cap = cap; }

    public String getCitta() { return citta; }
    public void setCitta(String citta) { this.citta = citta; }

    public String getProvincia() { return provincia; }
    public void setProvincia(String provincia) { this.provincia = provincia; }

    public String getCellulare() { return cellulare; }
    public void setCellulare(String cellulare) { this.cellulare = cellulare; }

    public boolean isPredefinito() { return predefinito; }
    public void setPredefinito(boolean predefinito) { this.predefinito = predefinito; }
}
