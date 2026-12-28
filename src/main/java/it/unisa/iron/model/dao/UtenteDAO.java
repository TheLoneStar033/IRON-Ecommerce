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
 * JDBC persistence for utente.
 *
 * Passwords: the bean carries passwordHash/passwordSalt already computed by
 * PasswordUtil. doSaveOrUpdate never touches credentials or the admin flag;
 * use doUpdatePassword to change a password.
 */
public class UtenteDAO implements GenericDAO<Utente, Integer> {

    private static final String TABLE = "utente";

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
     * Inserts a new user.
     *
     * @throws SQLIntegrityConstraintViolationException if email or username already exist
     *         (UNIQUE constraints): callers turn it into an inline form error.
     */
    @Override
    public void doSave(Utente u) throws SQLException {
        String sql = "INSERT INTO " + TABLE
                + " (username, email, password_hash, password_salt, nome, cognome, is_admin)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, u.getPasswordSalt());
            ps.setString(5, u.getNome());
            ps.setString(6, u.getCognome());
            ps.setBoolean(7, u.isAdmin());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    u.setIdUtente(keys.getInt(1));
                }
            }
        }
    }

    /** INSERT for a new bean; otherwise updates profile data (username, email, nome, cognome). */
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

    /**
     * Hard delete. A user who has placed orders cannot be deleted
     * (ordine.id_utente ON DELETE RESTRICT): in that case returns false.
     */
    @Override
    public boolean doDelete(Integer idUtente) throws SQLException {
        String sql = "DELETE FROM " + TABLE + " WHERE id_utente = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idUtente);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            return false;
        }
    }

    @Override
    public Utente doRetrieveByKey(Integer idUtente) throws SQLException {
        String sql = "SELECT * FROM " + TABLE + " WHERE id_utente = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idUtente);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    @Override
    public List<Utente> doRetrieveByCond(String condition, Object... params) throws SQLException {
        if (condition == null || condition.trim().isEmpty() || condition.contains(";")) {
            throw new IllegalArgumentException("Invalid condition");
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
        String sql = "SELECT * FROM " + TABLE + " ORDER BY " + orderBy;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            return mapAll(ps);
        }
    }

    /** @return the user including hash and salt (for password verification), or null. */
    public Utente doRetrieveByEmail(String email) throws SQLException {
        String sql = "SELECT * FROM " + TABLE + " WHERE email = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** For the AJAX availability check and server-side validation. */
    public boolean isEmailRegistrata(String email) throws SQLException {
        return exists("email", email);
    }

    /** For the AJAX availability check and server-side validation. */
    public boolean isUsernameRegistrato(String username) throws SQLException {
        return exists("username", username);
    }

    public void doUpdatePassword(int idUtente, String passwordHash, String passwordSalt) throws SQLException {
        String sql = "UPDATE " + TABLE + " SET password_hash = ?, password_salt = ? WHERE id_utente = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, passwordSalt);
            ps.setInt(3, idUtente);
            ps.executeUpdate();
        }
    }

    // ------------------------------------------------------------------ helpers

    /** column is always a constant from this class, never user input. */
    private boolean exists(String column, String value) throws SQLException {
        String sql = "SELECT 1 FROM " + TABLE + " WHERE " + column + " = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, value);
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
        u.setPasswordSalt(rs.getString("password_salt"));
        u.setNome(rs.getString("nome"));
        u.setCognome(rs.getString("cognome"));
        u.setAdmin(rs.getBoolean("is_admin"));
        Timestamp created = rs.getTimestamp("created_at");
        u.setCreatedAt(created == null ? null : created.toLocalDateTime());
        return u;
    }
}
