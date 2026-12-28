package it.unisa.iron.model;

import java.io.Serializable;

/**
 * Table metodo_pagamento. Only masked data is stored: never the full card
 * number or the CVV.
 */
public class MetodoPagamento implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum Tipo { CARTA, PAYPAL, BONIFICO }

    private int idMetodo;
    private int idUtente;
    private Tipo tipo;
    private String titolare;
    private String ultimeCifre;
    private String scadenza;
    private String emailPaypal;
    private boolean predefinito;

    public MetodoPagamento() {
    }

    public int getIdMetodo() { return idMetodo; }
    public void setIdMetodo(int idMetodo) { this.idMetodo = idMetodo; }

    public int getIdUtente() { return idUtente; }
    public void setIdUtente(int idUtente) { this.idUtente = idUtente; }

    public Tipo getTipo() { return tipo; }
    public void setTipo(Tipo tipo) { this.tipo = tipo; }

    public String getTitolare() { return titolare; }
    public void setTitolare(String titolare) { this.titolare = titolare; }

    public String getUltimeCifre() { return ultimeCifre; }
    public void setUltimeCifre(String ultimeCifre) { this.ultimeCifre = ultimeCifre; }

    public String getScadenza() { return scadenza; }
    public void setScadenza(String scadenza) { this.scadenza = scadenza; }

    public String getEmailPaypal() { return emailPaypal; }
    public void setEmailPaypal(String emailPaypal) { this.emailPaypal = emailPaypal; }

    public boolean isPredefinito() { return predefinito; }
    public void setPredefinito(boolean predefinito) { this.predefinito = predefinito; }

    /** Text shown to the user and copied into pagamento.riferimento, e.g. "**** 1234". */
    public String getDescrizione() {
        if (tipo == null) {
            return "";
        }
        switch (tipo) {
            case CARTA: return "Carta **** " + (ultimeCifre == null ? "" : ultimeCifre);
            case PAYPAL: return "PayPal " + (emailPaypal == null ? "" : emailPaypal);
            default: return "Bonifico bancario";
        }
    }
}
