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

import it.unisa.iron.model.Categoria;

/**
 * JDBC persistence for categoria.
 * Deleting a category is safe: prodotto.id_categoria is ON DELETE SET NULL,
 * so its products stay in the catalog without a category.
 * After any change call AppContextListener.refreshCategorie() to update the menu.
 */
public class CategoriaDAO implements GenericDAO<Categoria, Integer> {

    private static final String TABLE = "categoria";
    private static final Set<String> ORDER_WHITELIST = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "nome", "nome DESC", "id_categoria")));
    private static final String DEFAULT_ORDER = "nome";

    private final DataSource ds;

    public CategoriaDAO() {
        this(DBConnection.getDataSource());
    }

    public CategoriaDAO(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public void doSave(Categoria c) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO " + TABLE + " (nome, descrizione) VALUES (?, ?)", Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, c.getNome());
            ps.setString(2, c.getDescrizione());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    c.setIdCategoria(keys.getInt(1));
                }
            }
        }
    }

    @Override
    public void doSaveOrUpdate(Categoria c) throws SQLException {
        if (c.getIdCategoria() <= 0) {
            doSave(c);
            return;
        }
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE " + TABLE + " SET nome = ?, descrizione = ? WHERE id_categoria = ?")) {
            ps.setString(1, c.getNome());
            ps.setString(2, c.getDescrizione());
            ps.setInt(3, c.getIdCategoria());
            ps.executeUpdate();
        }
    }

    @Override
    public boolean doDelete(Integer idCategoria) throws SQLException {
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM " + TABLE + " WHERE id_categoria = ?")) {
            ps.setInt(1, idCategoria);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Categoria doRetrieveByKey(Integer idCategoria) throws SQLException {
        List<Categoria> l = doRetrieveByCond("id_categoria = ?", idCategoria);
        return l.isEmpty() ? null : l.get(0);
    }

    @Override
    public List<Categoria> doRetrieveByCond(String condition, Object... params) throws SQLException {
        if (condition == null || condition.trim().isEmpty() || condition.contains(";")) {
            throw new IllegalArgumentException("Invalid condition");
        }
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT * FROM " + TABLE + " WHERE " + condition + " ORDER BY " + DEFAULT_ORDER)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return mapAll(ps);
        }
    }

    @Override
    public List<Categoria> doRetrieveAll(String order) throws SQLException {
        String orderBy = (order != null && ORDER_WHITELIST.contains(order)) ? order : DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM " + TABLE + " ORDER BY " + orderBy)) {
            return mapAll(ps);
        }
    }

    /** All categories by name (used for the navigation menu). */
    public List<Categoria> doRetrieveAll() throws SQLException {
        return doRetrieveAll(null);
    }

    private static List<Categoria> mapAll(PreparedStatement ps) throws SQLException {
        List<Categoria> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Categoria c = new Categoria();
                c.setIdCategoria(rs.getInt("id_categoria"));
                c.setNome(rs.getString("nome"));
                c.setDescrizione(rs.getString("descrizione"));
                list.add(c);
            }
        }
        return list;
    }
}
