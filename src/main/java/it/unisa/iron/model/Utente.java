package it.unisa.iron.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Table utente. passwordHash/passwordSalt are cleared before storing the bean in session. */
public class Utente implements Serializable {

    private static final long serialVersionUID = 1L;

    private int idUtente;
    private String username;
    private String email;
    private String passwordHash;
    private String passwordSalt;
    private String nome;
    private String cognome;
    private boolean admin;
    private LocalDateTime createdAt;

    public Utente() {
    }

    public int getIdUtente() { return idUtente; }
    public void setIdUtente(int idUtente) { this.idUtente = idUtente; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getPasswordSalt() { return passwordSalt; }
    public void setPasswordSalt(String passwordSalt) { this.passwordSalt = passwordSalt; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCognome() { return cognome; }
    public void setCognome(String cognome) { this.cognome = cognome; }

    public boolean isAdmin() { return admin; }
    public void setAdmin(boolean admin) { this.admin = admin; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** Removes credentials so the bean can safely live in the HTTP session. */
    public void clearCredentials() {
        this.passwordHash = null;
        this.passwordSalt = null;
    }
}
