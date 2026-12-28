package it.unisa.iron.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import it.unisa.iron.model.Indirizzo;

/**
 * JDBC persistence for indirizzo (a user's saved shipping addresses).
 * Hard delete is safe: orders keep their own copy of the address.
 */
public class IndirizzoDAO implements GenericDAO<Indirizzo, Integer> {

    private static final String TABLE = "indirizzo";
    private static final Set<String> ORDER_WHITELIST = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "id_indirizzo", "is_default DESC, id_indirizzo")));
    private static final String DEFAULT_ORDER = "is_default DESC, id_indirizzo";

    private final DataSource ds;

    public IndirizzoDAO() {
        this(DBConnection.getDataSource());
    }

    public IndirizzoDAO(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public void doSave(Indirizzo i) throws SQLException {
        String sql = "INSERT INTO " + TABLE
                + " (id_utente, nome, cognome, via, numero_civico, cap, citta, provincia, cellulare, is_default)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, i.getIdUtente());
            setFields(ps, i, 2);
            ps.setBoolean(10, i.isPredefinito());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    i.setIdIndirizzo(keys.getInt(1));
                }
            }
        }
    }

    /** UPDATE only touches an address belonging to the bean's user. */
    @Override
    public void doSaveOrUpdate(Indirizzo i) throws SQLException {
        if (i.getIdIndirizzo() <= 0) {
            doSave(i);
            return;
        }
        String sql = "UPDATE " + TABLE + " SET nome = ?, cognome = ?, via = ?, numero_civico = ?, cap = ?,"
                + " citta = ?, provincia = ?, cellulare = ?, is_default = ? WHERE id_indirizzo = ? AND id_utente = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setFields(ps, i, 1);
            ps.setBoolean(9, i.isPredefinito());
            ps.setInt(10, i.getIdIndirizzo());
            ps.setInt(11, i.getIdUtente());
            ps.executeUpdate();
        }
    }

    @Override
    public boolean doDelete(Integer idIndirizzo) throws SQLException {
        String sql = "DELETE FROM " + TABLE + " WHERE id_indirizzo = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idIndirizzo);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Indirizzo doRetrieveByKey(Integer idIndirizzo) throws SQLException {
        List<Indirizzo> l = doRetrieveByCond("id_indirizzo = ?", idIndirizzo);
        return l.isEmpty() ? null : l.get(0);
    }

    @Override
    public List<Indirizzo> doRetrieveByCond(String condition, Object... params) throws SQLException {
        if (condition == null || condition.trim().isEmpty() || condition.contains(";")) {
            throw new IllegalArgumentException("Invalid condition");
        }
        String sql = "SELECT * FROM " + TABLE + " WHERE " + condition + " ORDER BY " + DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int k = 0; k < params.length; k++) {
                ps.setObject(k + 1, params[k]);
            }
            return mapAll(ps);
        }
    }

    @Override
    public List<Indirizzo> doRetrieveAll(String order) throws SQLException {
        String orderBy = (order != null && ORDER_WHITELIST.contains(order)) ? order : DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM " + TABLE + " ORDER BY " + orderBy)) {
            return mapAll(ps);
        }
    }

    public List<Indirizzo> doRetrieveByUtente(int idUtente) throws SQLException {
        return doRetrieveByCond("id_utente = ?", idUtente);
    }

    /** @return the address only if it belongs to that user, otherwise null. */
    public Indirizzo doRetrieveByKeyAndUtente(int idIndirizzo, int idUtente) throws SQLException {
        List<Indirizzo> l = doRetrieveByCond("id_indirizzo = ? AND id_utente = ?", idIndirizzo, idUtente);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Deletes only if the address belongs to that user. */
    public boolean doDeleteForUtente(int idIndirizzo, int idUtente) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE id_indirizzo = ? AND id_utente = ?")) {
            ps.setInt(1, idIndirizzo);
            ps.setInt(2, idUtente);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Makes one address the user's default and clears the flag on the others,
     * in a single UPDATE (so there is never more than one default).
     * @return false if the address does not belong to the user
     */
    public boolean doSetPredefinito(int idIndirizzo, int idUtente) throws SQLException {
        if (doRetrieveByKeyAndUtente(idIndirizzo, idUtente) == null) {
            return false;
        }
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE " + TABLE + " SET is_default = (id_indirizzo = ?) WHERE id_utente = ?")) {
            ps.setInt(1, idIndirizzo);
            ps.setInt(2, idUtente);
            ps.executeUpdate();
            return true;
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void setFields(PreparedStatement ps, Indirizzo i, int from) throws SQLException {
        ps.setString(from, i.getNome());
        ps.setString(from + 1, i.getCognome());
        ps.setString(from + 2, i.getVia());
        ps.setString(from + 3, i.getNumeroCivico());
        ps.setString(from + 4, i.getCap());
        ps.setString(from + 5, i.getCitta());
        ps.setString(from + 6, i.getProvincia());
        ps.setString(from + 7, i.getCellulare());
    }

    private static List<Indirizzo> mapAll(PreparedStatement ps) throws SQLException {
        List<Indirizzo> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Indirizzo i = new Indirizzo();
                i.setIdIndirizzo(rs.getInt("id_indirizzo"));
                i.setIdUtente(rs.getInt("id_utente"));
                i.setNome(rs.getString("nome"));
                i.setCognome(rs.getString("cognome"));
                i.setVia(rs.getString("via"));
                i.setNumeroCivico(rs.getString("numero_civico"));
                i.setCap(rs.getString("cap"));
                i.setCitta(rs.getString("citta"));
                i.setProvincia(rs.getString("provincia"));
                i.setCellulare(rs.getString("cellulare"));
                i.setPredefinito(rs.getBoolean("is_default"));
                list.add(i);
            }
        }
        return list;
    }
}
