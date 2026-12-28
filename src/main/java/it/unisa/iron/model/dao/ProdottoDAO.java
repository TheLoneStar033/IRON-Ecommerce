package it.unisa.iron.model.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import it.unisa.iron.model.Prodotto;

/**
 * JDBC persistence for prodotto. Sample DAO for the project: every query is a
 * PreparedStatement and every connection is closed (returned to the pool) by
 * try-with-resources.
 *
 * doDelete is a SOFT delete (is_deleted = TRUE): products referenced by
 * dettaglio_ordine cannot be removed (FK ON DELETE RESTRICT), and order history
 * must stay intact. Listing methods hide deleted products; doRetrieveByKey
 * does not, so old orders can still show them.
 */
public class ProdottoDAO implements GenericDAO<Prodotto, Integer> {

    private static final String TABLE = "prodotto";

    /** Allowed ORDER BY clauses: anything else falls back to the default. */
    private static final Set<String> ORDER_WHITELIST = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "nome", "nome DESC", "prezzo", "prezzo DESC", "created_at", "created_at DESC", "id_prodotto")));
    private static final String DEFAULT_ORDER = "nome";

    private final DataSource ds;

    public ProdottoDAO() {
        this(DBConnection.getDataSource());
    }

    public ProdottoDAO(DataSource ds) {
        this.ds = ds;
    }

    @Override
    public void doSave(Prodotto p) throws SQLException {
        String sql = "INSERT INTO " + TABLE
                + " (id_categoria, nome, descrizione, prezzo, iva, disponibilita, immagine)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            setWritableFields(ps, p);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setIdProdotto(keys.getInt(1));
                }
            }
        }
    }

    @Override
    public void doSaveOrUpdate(Prodotto p) throws SQLException {
        if (p.getIdProdotto() <= 0) {
            doSave(p);
            return;
        }
        String sql = "UPDATE " + TABLE
                + " SET id_categoria = ?, nome = ?, descrizione = ?, prezzo = ?, iva = ?,"
                + " disponibilita = ?, immagine = ? WHERE id_prodotto = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            setWritableFields(ps, p);
            ps.setInt(8, p.getIdProdotto());
            ps.executeUpdate();
        }
    }

    /** Soft delete. */
    @Override
    public boolean doDelete(Integer idProdotto) throws SQLException {
        String sql = "UPDATE " + TABLE + " SET is_deleted = TRUE WHERE id_prodotto = ? AND is_deleted = FALSE";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idProdotto);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public Prodotto doRetrieveByKey(Integer idProdotto) throws SQLException {
        String sql = "SELECT * FROM " + TABLE + " WHERE id_prodotto = ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idProdotto);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    @Override
    public List<Prodotto> doRetrieveByCond(String condition, Object... params) throws SQLException {
        return doRetrieveByCond(condition, null, params);
    }

    /** Same as doRetrieveByCond, with an ORDER BY clause from the whitelist (null = default). */
    public List<Prodotto> doRetrieveByCond(String condition, String order, Object... params) throws SQLException {
        if (condition == null || condition.trim().isEmpty() || condition.contains(";")) {
            throw new IllegalArgumentException("Invalid condition");
        }
        String sql = "SELECT * FROM " + TABLE + " WHERE is_deleted = FALSE AND (" + condition + ")"
                + " ORDER BY " + safeOrder(order);
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return mapAll(ps);
        }
    }

    @Override
    public List<Prodotto> doRetrieveAll(String order) throws SQLException {
        String sql = "SELECT * FROM " + TABLE + " WHERE is_deleted = FALSE ORDER BY " + safeOrder(order);
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            return mapAll(ps);
        }
    }

    public List<Prodotto> doRetrieveByCategoria(int idCategoria, String order) throws SQLException {
        return doRetrieveByCond("id_categoria = ?", order, idCategoria);
    }

    /** Catalog search: the text may appear anywhere in the name or the description. */
    public List<Prodotto> doSearch(String testo, String order) throws SQLException {
        String like = "%" + escapeLike(testo) + "%";
        return doRetrieveByCond("nome LIKE ? ESCAPE '!' OR descrizione LIKE ? ESCAPE '!'", order, like, like);
    }

    /**
     * Search-bar suggestions: names containing the text, names that START with
     * it listed first.
     */
    public List<Prodotto> doSearchByNome(String testo, int limit) throws SQLException {
        String sql = "SELECT * FROM " + TABLE
                + " WHERE is_deleted = FALSE AND nome LIKE ? ESCAPE '!'"
                + " ORDER BY (nome LIKE ? ESCAPE '!') DESC, nome LIMIT ?";
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String escaped = escapeLike(testo);
            ps.setString(1, "%" + escaped + "%");
            ps.setString(2, escaped + "%");
            ps.setInt(3, limit);
            return mapAll(ps);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String safeOrder(String order) {
        return (order != null && ORDER_WHITELIST.contains(order)) ? order : DEFAULT_ORDER;
    }

    private static void setWritableFields(PreparedStatement ps, Prodotto p) throws SQLException {
        if (p.getIdCategoria() == null) {
            ps.setNull(1, Types.INTEGER);
        } else {
            ps.setInt(1, p.getIdCategoria());
        }
        ps.setString(2, p.getNome());
        ps.setString(3, p.getDescrizione());
        ps.setBigDecimal(4, p.getPrezzo());
        ps.setBigDecimal(5, p.getIva());
        ps.setInt(6, p.getDisponibilita());
        ps.setString(7, p.getImmagine());
    }

    private static List<Prodotto> mapAll(PreparedStatement ps) throws SQLException {
        List<Prodotto> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    private static Prodotto map(ResultSet rs) throws SQLException {
        Prodotto p = new Prodotto();
        p.setIdProdotto(rs.getInt("id_prodotto"));
        int cat = rs.getInt("id_categoria");
        p.setIdCategoria(rs.wasNull() ? null : cat);
        p.setNome(rs.getString("nome"));
        p.setDescrizione(rs.getString("descrizione"));
        p.setPrezzo(rs.getBigDecimal("prezzo"));
        p.setIva(rs.getBigDecimal("iva"));
        p.setDisponibilita(rs.getInt("disponibilita"));
        p.setImmagine(rs.getString("immagine"));
        p.setEliminato(rs.getBoolean("is_deleted"));
        Timestamp created = rs.getTimestamp("created_at");
        p.setCreatedAt(created == null ? null : created.toLocalDateTime());
        return p;
    }

    private static String escapeLike(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }
}
