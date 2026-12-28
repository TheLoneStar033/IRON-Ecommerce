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

import it.unisa.iron.model.MetodoPagamento;

/**
 * JDBC persistence for metodo_pagamento. Stores masked data only (last 4
 * digits, expiry, holder / PayPal email): never a full card number or CVV.
 */
public class MetodoPagamentoDAO implements GenericDAO<MetodoPagamento, Integer> {

    private static final String TABLE = "metodo_pagamento";
    private static final Set<String> ORDER_WHITELIST = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "id_metodo", "is_default DESC, id_metodo")));
    private static final String DEFAULT_ORDER = "is_default DESC, id_metodo";

    private final DataSource ds;

    public MetodoPagamentoDAO() {
        this(DBConnection.getDataSource());
    }

    public MetodoPagamentoDAO(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public void doSave(MetodoPagamento m) throws SQLException {
        String sql = "INSERT INTO " + TABLE
                + " (id_utente, tipo, titolare, ultime_cifre, scadenza, email_paypal, is_default)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, m.getIdUtente());
            ps.setString(2, m.getTipo().name());
            ps.setString(3, m.getTitolare());
            ps.setString(4, m.getUltimeCifre());
            ps.setString(5, m.getScadenza());
            ps.setString(6, m.getEmailPaypal());
            ps.setBoolean(7, m.isPredefinito());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    m.setIdMetodo(keys.getInt(1));
                }
            }
        }
    }

    /** UPDATE only touches a method belonging to the bean's user. */
    @Override
    public void doSaveOrUpdate(MetodoPagamento m) throws SQLException {
        if (m.getIdMetodo() <= 0) {
            doSave(m);
            return;
        }
        String sql = "UPDATE " + TABLE + " SET tipo = ?, titolare = ?, ultime_cifre = ?, scadenza = ?,"
                + " email_paypal = ?, is_default = ? WHERE id_metodo = ? AND id_utente = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, m.getTipo().name());
            ps.setString(2, m.getTitolare());
            ps.setString(3, m.getUltimeCifre());
            ps.setString(4, m.getScadenza());
            ps.setString(5, m.getEmailPaypal());
            ps.setBoolean(6, m.isPredefinito());
            ps.setInt(7, m.getIdMetodo());
            ps.setInt(8, m.getIdUtente());
            ps.executeUpdate();
        }
    }

    @Override
    public boolean doDelete(Integer idMetodo) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE id_metodo = ?")) {
            ps.setInt(1, idMetodo);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public MetodoPagamento doRetrieveByKey(Integer idMetodo) throws SQLException {
        List<MetodoPagamento> l = doRetrieveByCond("id_metodo = ?", idMetodo);
        return l.isEmpty() ? null : l.get(0);
    }

    @Override
    public List<MetodoPagamento> doRetrieveByCond(String condition, Object... params) throws SQLException {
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
    public List<MetodoPagamento> doRetrieveAll(String order) throws SQLException {
        String orderBy = (order != null && ORDER_WHITELIST.contains(order)) ? order : DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM " + TABLE + " ORDER BY " + orderBy)) {
            return mapAll(ps);
        }
    }

    public List<MetodoPagamento> doRetrieveByUtente(int idUtente) throws SQLException {
        return doRetrieveByCond("id_utente = ?", idUtente);
    }

    /** @return the method only if it belongs to that user, otherwise null. */
    public MetodoPagamento doRetrieveByKeyAndUtente(int idMetodo, int idUtente) throws SQLException {
        List<MetodoPagamento> l = doRetrieveByCond("id_metodo = ? AND id_utente = ?", idMetodo, idUtente);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Deletes only if the method belongs to that user. */
    public boolean doDeleteForUtente(int idMetodo, int idUtente) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE id_metodo = ? AND id_utente = ?")) {
            ps.setInt(1, idMetodo);
            ps.setInt(2, idUtente);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Makes one method the user's default and clears the flag on the others (single UPDATE).
     * @return false if the method does not belong to the user
     */
    public boolean doSetPredefinito(int idMetodo, int idUtente) throws SQLException {
        if (doRetrieveByKeyAndUtente(idMetodo, idUtente) == null) {
            return false;
        }
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE " + TABLE + " SET is_default = (id_metodo = ?) WHERE id_utente = ?")) {
            ps.setInt(1, idMetodo);
            ps.setInt(2, idUtente);
            ps.executeUpdate();
            return true;
        }
    }

    private static List<MetodoPagamento> mapAll(PreparedStatement ps) throws SQLException {
        List<MetodoPagamento> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MetodoPagamento m = new MetodoPagamento();
                m.setIdMetodo(rs.getInt("id_metodo"));
                m.setIdUtente(rs.getInt("id_utente"));
                m.setTipo(MetodoPagamento.Tipo.valueOf(rs.getString("tipo")));
                m.setTitolare(rs.getString("titolare"));
                m.setUltimeCifre(rs.getString("ultime_cifre"));
                m.setScadenza(rs.getString("scadenza"));
                m.setEmailPaypal(rs.getString("email_paypal"));
                m.setPredefinito(rs.getBoolean("is_default"));
                list.add(m);
            }
        }
        return list;
    }
}
