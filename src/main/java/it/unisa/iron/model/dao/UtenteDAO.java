package it.unisa.iron.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import it.unisa.iron.model.Utente;

/**
 * DAO della tabella utente (JDBC con PreparedStatement).
 * La password arriva già cifrata (PasswordUtil.hash). doSaveOrUpdate non modifica
 * mai la password né il flag admin: per la password c'è doUpdatePassword.
 */
public class UtenteDAO implements GenericDAO<Utente, Integer> {

    private static final String TABLE = "utente";

    // ordinamenti ammessi per doRetrieveAll: niente testo libero nella query
    private static final Set<String> ORDER_WHITELIST = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "id_utente", "cognome", "cognome DESC", "email", "created_at", "created_at DESC")));
    private static final String DEFAULT_ORDER = "cognome";

    private final DataSource ds;

    public UtenteDAO() {
        this(DBConnection.getDataSource());
    }

    public UtenteDAO(DataSource ds) {
        this.ds = ds;
    }

    /**
     * Inserisce un nuovo utente.
     * Se email o username esistono già, MySQL lancia SQLIntegrityConstraintViolationException (vincolo UNIQUE).
     */
    @Override
    public void doSave(Utente u) throws SQLException {
        String sql = "INSERT INTO " + TABLE
                + " (username, email, password_hash, nome, cognome, is_admin) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getNome());
            ps.setString(5, u.getCognome());
            ps.setBoolean(6, u.isAdmin());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    u.setIdUtente(keys.getInt(1));
                }
            }
        }
    }

    /** Nuovo utente -> INSERT; utente esistente -> aggiorna i dati del profilo. */
    @Override
    public void doSaveOrUpdate(Utente u) throws SQLException {
        if (u.getIdUtente() <= 0) {
            doSave(u);
            return;
        }
        String sql = "UPDATE " + TABLE + " SET username = ?, email = ?, nome = ?, cognome = ? WHERE id_utente = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getNome());
            ps.setString(4, u.getCognome());
            ps.setInt(5, u.getIdUtente());
            ps.executeUpdate();
        }
    }

    /** Cancella l'utente. Se ha fatto ordini il database lo impedisce (ON DELETE RESTRICT): restituisce false. */
    @Override
    public boolean doDelete(Integer idUtente) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE id_utente = ?")) {
            ps.setInt(1, idUtente);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            return false;
        }
    }

    @Override
    public Utente doRetrieveByKey(Integer idUtente) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM " + TABLE + " WHERE id_utente = ?")) {
            ps.setInt(1, idUtente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    @Override
    public List<Utente> doRetrieveByCond(String condition, Object... params) throws SQLException {
        if (condition == null || condition.trim().isEmpty() || condition.contains(";")) {
            throw new IllegalArgumentException("Condizione non valida");
        }
        String sql = "SELECT * FROM " + TABLE + " WHERE " + condition + " ORDER BY " + DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return mapAll(ps);
        }
    }

    @Override
    public List<Utente> doRetrieveAll(String order) throws SQLException {
        String orderBy = (order != null && ORDER_WHITELIST.contains(order)) ? order : DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM " + TABLE + " ORDER BY " + orderBy)) {
            return mapAll(ps);
        }
    }

    /** Per il login: restituisce l'utente con l'hash della password, oppure null. */
    public Utente doRetrieveByEmail(String email) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM " + TABLE + " WHERE email = ?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Per il controllo AJAX in registrazione: l'email è già usata? */
    public boolean isEmailRegistrata(String email) throws SQLException {
        return esiste("SELECT 1 FROM " + TABLE + " WHERE email = ?", email);
    }

    /** Per il controllo AJAX in registrazione: lo username è già usato? */
    public boolean isUsernameRegistrato(String username) throws SQLException {
        return esiste("SELECT 1 FROM " + TABLE + " WHERE username = ?", username);
    }

    /** Cambio password: riceve il nuovo hash già calcolato. */
    public void doUpdatePassword(int idUtente, String passwordHash) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE " + TABLE + " SET password_hash = ? WHERE id_utente = ?")) {
            ps.setString(1, passwordHash);
            ps.setInt(2, idUtente);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ metodi di supporto

    private boolean esiste(String sql, String valore) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, valore);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static List<Utente> mapAll(PreparedStatement ps) throws SQLException {
        List<Utente> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    private static Utente map(ResultSet rs) throws SQLException {
        Utente u = new Utente();
        u.setIdUtente(rs.getInt("id_utente"));
        u.setUsername(rs.getString("username"));
        u.setEmail(rs.getString("email"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setNome(rs.getString("nome"));
        u.setCognome(rs.getString("cognome"));
        u.setAdmin(rs.getBoolean("is_admin"));
        Timestamp created = rs.getTimestamp("created_at");
        u.setCreatedAt(created == null ? null : created.toLocalDateTime());
        return u;
    }
}
