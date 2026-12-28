package it.unisa.iron.model.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.sql.DataSource;

import it.unisa.iron.model.DettaglioOrdine;
import it.unisa.iron.model.MetodoPagamento;
import it.unisa.iron.model.Ordine;
import it.unisa.iron.model.Pagamento;
import it.unisa.iron.model.Spedizione;

/**
 * JDBC persistence for ordine + dettaglio_ordine + spedizione + pagamento.
 *
 * doSaveCompleto places an order in ONE transaction:
 *   1. locks every product row (SELECT ... FOR UPDATE, in id order to avoid deadlocks);
 *   2. checks it still exists and has enough stock;
 *   3. copies name, net price and VAT into the order lines (price snapshot);
 *   4. decrements the stock;
 *   5. computes shipping and total, and compares the total with the one the user saw;
 *   6. inserts ordine, dettaglio_ordine, spedizione, pagamento.
 * Any failure rolls everything back: no half-saved orders, no stock lost.
 */
public class OrdineDAO implements GenericDAO<Ordine, Integer> {

    private static final Set<String> ORDER_WHITELIST = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "o.data_ordine DESC", "o.data_ordine", "o.totale DESC", "o.id_ordine DESC")));
    private static final String DEFAULT_ORDER = "o.data_ordine DESC, o.id_ordine DESC";

    /**
     * Order header + item count + customer account data. In conditions, refer to
     * order columns as o.xxx and customer columns as u.xxx.
     */
    private static final String SELECT_LISTA = "SELECT o.*, "
            + "(SELECT COALESCE(SUM(d.quantita), 0) FROM dettaglio_ordine d WHERE d.id_ordine = o.id_ordine) AS n_articoli, "
            + "u.nome AS cliente_nome, u.cognome AS cliente_cognome, u.email AS cliente_email "
            + "FROM ordine o JOIN utente u ON u.id_utente = o.id_utente";

    private final DataSource ds;

    public OrdineDAO() {
        this(DBConnection.getDataSource());
    }

    public OrdineDAO(DataSource ds) {
        this.ds = ds;
    }

    // ================================================================== checkout

    /**
     * Places the order (see class comment). The order must contain: idUtente,
     * shipping address snapshot, lines with idProdotto + quantita, a Spedizione
     * with its tipo, and a Pagamento with metodo + riferimento. Everything else
     * (prices, shipping cost, totals, dates) is computed here.
     *
     * @param totaleAtteso the total shown to the user when they confirmed; null = do not check
     * @return the new order id
     * @throws CheckoutException for business problems (already rolled back)
     */
    public int doSaveCompleto(Ordine ordine, BigDecimal totaleAtteso) throws SQLException, CheckoutException {
        List<DettaglioOrdine> righe = new ArrayList<>(ordine.getDettagli());
        if (righe.isEmpty()) {
            throw new IllegalArgumentException("Order without lines");
        }
        righe.sort(Comparator.comparingInt(DettaglioOrdine::getIdProdotto));

        try (Connection con = ds.getConnection()) {
            boolean autoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                bloccaEAggiornaScorte(con, righe);

                BigDecimal subtotale = BigDecimal.ZERO;
                for (DettaglioOrdine d : righe) {
                    subtotale = subtotale.add(d.getTotale());
                }
                LocalDateTime adesso = LocalDateTime.now();
                Spedizione sp = ordine.getSpedizione();
                sp.setSpese(Spedizione.calcolaSpese(sp.getTipo(), subtotale));
                sp.setConsegnaStimata(Spedizione.stimaConsegna(sp.getTipo(), adesso.toLocalDate()));
                BigDecimal totale = subtotale.add(sp.getSpese());
                if (totaleAtteso != null && totale.compareTo(totaleAtteso) != 0) {
                    throw new CheckoutException(CheckoutException.Motivo.PREZZI_CAMBIATI, null);
                }
                ordine.setTotale(totale);
                ordine.setDataOrdine(adesso);
                ordine.getPagamento().setImporto(totale);
                ordine.getPagamento().setDataPagamento(adesso);

                int idOrdine = inserisciOrdine(con, ordine);
                inserisciDettagli(con, idOrdine, righe);
                inserisciSpedizione(con, idOrdine, sp);
                inserisciPagamento(con, idOrdine, ordine.getPagamento());

                con.commit();
                ordine.setIdOrdine(idOrdine);
                ordine.setDettagli(righe);
                return idOrdine;
            } catch (SQLException | CheckoutException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(autoCommit);
            }
        }
    }

    private static void bloccaEAggiornaScorte(Connection con, List<DettaglioOrdine> righe)
            throws SQLException, CheckoutException {
        String select = "SELECT nome, prezzo, iva, disponibilita, is_deleted FROM prodotto WHERE id_prodotto = ? FOR UPDATE";
        String update = "UPDATE prodotto SET disponibilita = disponibilita - ? WHERE id_prodotto = ?";
        try (PreparedStatement psSel = con.prepareStatement(select);
             PreparedStatement psUpd = con.prepareStatement(update)) {
            for (DettaglioOrdine d : righe) {
                psSel.setInt(1, d.getIdProdotto());
                try (ResultSet rs = psSel.executeQuery()) {
                    if (!rs.next() || rs.getBoolean("is_deleted")) {
                        throw new CheckoutException(CheckoutException.Motivo.PRODOTTO_NON_DISPONIBILE, d.getNomeProdotto());
                    }
                    if (rs.getInt("disponibilita") < d.getQuantita()) {
                        throw new CheckoutException(CheckoutException.Motivo.SCORTE_INSUFFICIENTI, rs.getString("nome"));
                    }
                    d.setNomeProdotto(rs.getString("nome"));
                    d.setPrezzoUnitario(rs.getBigDecimal("prezzo"));
                    d.setIva(rs.getBigDecimal("iva"));
                }
                psUpd.setInt(1, d.getQuantita());
                psUpd.setInt(2, d.getIdProdotto());
                psUpd.executeUpdate();
            }
        }
    }

    private static int inserisciOrdine(Connection con, Ordine o) throws SQLException {
        String sql = "INSERT INTO ordine (id_utente, data_ordine, stato, totale, sped_nome, sped_cognome, sped_via,"
                + " sped_civico, sped_cap, sped_citta, sped_provincia, sped_cellulare)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, o.getIdUtente());
            ps.setTimestamp(2, Timestamp.valueOf(o.getDataOrdine()));
            ps.setString(3, o.getStato().name());
            ps.setBigDecimal(4, o.getTotale());
            ps.setString(5, o.getSpedNome());
            ps.setString(6, o.getSpedCognome());
            ps.setString(7, o.getSpedVia());
            ps.setString(8, o.getSpedCivico());
            ps.setString(9, o.getSpedCap());
            ps.setString(10, o.getSpedCitta());
            ps.setString(11, o.getSpedProvincia());
            ps.setString(12, o.getSpedCellulare());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No id generated for ordine");
                }
                return keys.getInt(1);
            }
        }
    }

    private static void inserisciDettagli(Connection con, int idOrdine, List<DettaglioOrdine> righe) throws SQLException {
        String sql = "INSERT INTO dettaglio_ordine (id_ordine, id_prodotto, nome_prodotto, quantita, prezzo_unitario, iva)"
                + " VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (DettaglioOrdine d : righe) {
                ps.setInt(1, idOrdine);
                ps.setInt(2, d.getIdProdotto());
                ps.setString(3, d.getNomeProdotto());
                ps.setInt(4, d.getQuantita());
                ps.setBigDecimal(5, d.getPrezzoUnitario());
                ps.setBigDecimal(6, d.getIva());
                ps.addBatch();
                d.setIdOrdine(idOrdine);
            }
            ps.executeBatch();
        }
    }

    private static void inserisciSpedizione(Connection con, int idOrdine, Spedizione s) throws SQLException {
        String sql = "INSERT INTO spedizione (id_ordine, tipo, spese, consegna_stimata) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idOrdine);
            ps.setString(2, s.getTipo().name());
            ps.setBigDecimal(3, s.getSpese());
            if (s.getConsegnaStimata() == null) {
                ps.setNull(4, Types.DATE);
            } else {
                ps.setDate(4, Date.valueOf(s.getConsegnaStimata()));
            }
            ps.executeUpdate();
            s.setIdOrdine(idOrdine);
        }
    }

    private static void inserisciPagamento(Connection con, int idOrdine, Pagamento p) throws SQLException {
        String sql = "INSERT INTO pagamento (id_ordine, importo, data_pagamento, metodo, riferimento) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idOrdine);
            ps.setBigDecimal(2, p.getImporto());
            ps.setTimestamp(3, Timestamp.valueOf(p.getDataPagamento()));
            ps.setString(4, p.getMetodo().name());
            ps.setString(5, p.getRiferimento());
            ps.executeUpdate();
            p.setIdOrdine(idOrdine);
        }
    }

    // ================================================================== GenericDAO

    /** Same as doSaveCompleto without the total check; business errors become SQLException. */
    @Override
    public void doSave(Ordine ordine) throws SQLException {
        try {
            doSaveCompleto(ordine, null);
        } catch (CheckoutException e) {
            throw new SQLException(e.getMessage(), e);
        }
    }

    /** New order -> doSave; existing order -> only its status can change. */
    @Override
    public void doSaveOrUpdate(Ordine ordine) throws SQLException {
        if (ordine.getIdOrdine() <= 0) {
            doSave(ordine);
            return;
        }
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE ordine SET stato = ? WHERE id_ordine = ?")) {
            ps.setString(1, ordine.getStato().name());
            ps.setInt(2, ordine.getIdOrdine());
            ps.executeUpdate();
        }
    }

    /**
     * Orders are never physically deleted (invoices must stay): this cancels
     * an order still IN_ELABORAZIONE and puts its items back in stock, in one transaction.
     *
     * @return false if the order does not exist or can no longer be cancelled
     */
    @Override
    public boolean doDelete(Integer idOrdine) throws SQLException {
        try (Connection con = ds.getConnection()) {
            boolean autoCommit = con.getAutoCommit();
            con.setAutoCommit(false);
            try {
                int n;
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE ordine SET stato = 'ANNULLATO' WHERE id_ordine = ? AND stato = 'IN_ELABORAZIONE'")) {
                    ps.setInt(1, idOrdine);
                    n = ps.executeUpdate();
                }
                if (n == 0) {
                    con.rollback();
                    return false;
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE prodotto p JOIN dettaglio_ordine d ON d.id_prodotto = p.id_prodotto"
                                + " SET p.disponibilita = p.disponibilita + d.quantita WHERE d.id_ordine = ?")) {
                    ps.setInt(1, idOrdine);
                    ps.executeUpdate();
                }
                con.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(autoCommit);
            }
        }
    }

    /** Full order: header, lines, shipping and payment. */
    @Override
    public Ordine doRetrieveByKey(Integer idOrdine) throws SQLException {
        try (Connection con = ds.getConnection()) {
            Ordine o;
            try (PreparedStatement ps = con.prepareStatement(SELECT_LISTA + " WHERE o.id_ordine = ?")) {
                ps.setInt(1, idOrdine);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    o = mapOrdine(rs);
                }
            }
            o.setDettagli(caricaDettagli(con, idOrdine));
            o.setSpedizione(caricaSpedizione(con, idOrdine));
            o.setPagamento(caricaPagamento(con, idOrdine));
            return o;
        }
    }

    /** Order headers only (no lines), with numeroArticoli. */
    @Override
    public List<Ordine> doRetrieveByCond(String condition, Object... params) throws SQLException {
        if (condition == null || condition.trim().isEmpty() || condition.contains(";")) {
            throw new IllegalArgumentException("Invalid condition");
        }
        String sql = SELECT_LISTA + " WHERE " + condition + " ORDER BY " + DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int k = 0; k < params.length; k++) {
                ps.setObject(k + 1, params[k]);
            }
            return mapLista(ps);
        }
    }

    @Override
    public List<Ordine> doRetrieveAll(String order) throws SQLException {
        String orderBy = (order != null && ORDER_WHITELIST.contains(order)) ? order : DEFAULT_ORDER;
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_LISTA + " ORDER BY " + orderBy)) {
            return mapLista(ps);
        }
    }

    /** A customer's order history, newest first. */
    public List<Ordine> doRetrieveByUtente(int idUtente) throws SQLException {
        return doRetrieveByCond("o.id_utente = ?", idUtente);
    }

    /**
     * Admin search. Every filter is optional (null = not applied):
     *
     * @param da       orders placed on or after this day
     * @param a        orders placed on or before this day (whole day included)
     * @param idUtente one customer's orders
     * @param cliente  text contained in the customer's name, surname, "name surname",
     *                 email or username
     * @param stato    only orders in this status
     */
    public List<Ordine> doRetrieveFiltrati(LocalDate da, LocalDate a, Integer idUtente, String cliente,
                                           Ordine.Stato stato) throws SQLException {
        StringBuilder cond = new StringBuilder("1 = 1");
        List<Object> params = new ArrayList<>();
        if (da != null) {
            cond.append(" AND o.data_ordine >= ?");
            params.add(Timestamp.valueOf(da.atStartOfDay()));
        }
        if (a != null) {
            cond.append(" AND o.data_ordine < ?");                     // < next day: the whole day "a" counts
            params.add(Timestamp.valueOf(a.plusDays(1).atStartOfDay()));
        }
        if (idUtente != null) {
            cond.append(" AND o.id_utente = ?");
            params.add(idUtente);
        }
        if (cliente != null && !cliente.trim().isEmpty()) {
            cond.append(" AND (u.nome LIKE ? ESCAPE '!' OR u.cognome LIKE ? ESCAPE '!' OR u.email LIKE ? ESCAPE '!'"
                    + " OR u.username LIKE ? ESCAPE '!' OR CONCAT(u.nome, ' ', u.cognome) LIKE ? ESCAPE '!')");
            String like = "%" + escapeLike(cliente.trim()) + "%";
            for (int i = 0; i < 5; i++) {
                params.add(like);
            }
        }
        if (stato != null) {
            cond.append(" AND o.stato = ?");
            params.add(stato.name());
        }
        return doRetrieveByCond(cond.toString(), params.toArray());
    }

    /**
     * Changes the status only if the order is still in the status the admin saw
     * (prevents two admins overwriting each other) and the change is allowed.
     * Cancelling goes through doDelete, which also restores the stock.
     *
     * @return false if the order is not in statoAttuale any more or the change is not allowed
     */
    public boolean doAggiornaStato(int idOrdine, Ordine.Stato statoAttuale, Ordine.Stato nuovo) throws SQLException {
        if (!statoAttuale.puoPassareA(nuovo)) {
            return false;
        }
        if (nuovo == Ordine.Stato.ANNULLATO) {
            return doDelete(idOrdine);   // only from IN_ELABORAZIONE, restocks in one transaction
        }
        try (Connection con = ds.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE ordine SET stato = ? WHERE id_ordine = ? AND stato = ?")) {
            ps.setString(1, nuovo.name());
            ps.setInt(2, idOrdine);
            ps.setString(3, statoAttuale.name());
            return ps.executeUpdate() > 0;
        }
    }

    private static String escapeLike(String s) {
        return s.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    // ================================================================== mapping

    private static List<Ordine> mapLista(PreparedStatement ps) throws SQLException {
        List<Ordine> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapOrdine(rs));
            }
        }
        return list;
    }

    private static Ordine mapOrdine(ResultSet rs) throws SQLException {
        Ordine o = new Ordine();
        o.setIdOrdine(rs.getInt("id_ordine"));
        o.setIdUtente(rs.getInt("id_utente"));
        Timestamp data = rs.getTimestamp("data_ordine");
        o.setDataOrdine(data == null ? null : data.toLocalDateTime());
        o.setStato(Ordine.Stato.valueOf(rs.getString("stato")));
        o.setTotale(rs.getBigDecimal("totale"));
        o.setSpedNome(rs.getString("sped_nome"));
        o.setSpedCognome(rs.getString("sped_cognome"));
        o.setSpedVia(rs.getString("sped_via"));
        o.setSpedCivico(rs.getString("sped_civico"));
        o.setSpedCap(rs.getString("sped_cap"));
        o.setSpedCitta(rs.getString("sped_citta"));
        o.setSpedProvincia(rs.getString("sped_provincia"));
        o.setSpedCellulare(rs.getString("sped_cellulare"));
        o.setNumeroArticoli(rs.getInt("n_articoli"));
        o.setClienteNome(rs.getString("cliente_nome"));
        o.setClienteCognome(rs.getString("cliente_cognome"));
        o.setClienteEmail(rs.getString("cliente_email"));
        return o;
    }

    private static List<DettaglioOrdine> caricaDettagli(Connection con, int idOrdine) throws SQLException {
        List<DettaglioOrdine> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT * FROM dettaglio_ordine WHERE id_ordine = ? ORDER BY id_dettaglio")) {
            ps.setInt(1, idOrdine);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DettaglioOrdine d = new DettaglioOrdine();
                    d.setIdDettaglio(rs.getInt("id_dettaglio"));
                    d.setIdOrdine(rs.getInt("id_ordine"));
                    d.setIdProdotto(rs.getInt("id_prodotto"));
                    d.setNomeProdotto(rs.getString("nome_prodotto"));
                    d.setQuantita(rs.getInt("quantita"));
                    d.setPrezzoUnitario(rs.getBigDecimal("prezzo_unitario"));
                    d.setIva(rs.getBigDecimal("iva"));
                    list.add(d);
                }
            }
        }
        return list;
    }

    private static Spedizione caricaSpedizione(Connection con, int idOrdine) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM spedizione WHERE id_ordine = ?")) {
            ps.setInt(1, idOrdine);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Spedizione s = new Spedizione();
                s.setIdOrdine(idOrdine);
                s.setTipo(Spedizione.Tipo.valueOf(rs.getString("tipo")));
                s.setSpese(rs.getBigDecimal("spese"));
                Date d = rs.getDate("consegna_stimata");
                s.setConsegnaStimata(d == null ? null : d.toLocalDate());
                return s;
            }
        }
    }

    private static Pagamento caricaPagamento(Connection con, int idOrdine) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT * FROM pagamento WHERE id_ordine = ?")) {
            ps.setInt(1, idOrdine);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Pagamento p = new Pagamento();
                p.setIdOrdine(idOrdine);
                p.setImporto(rs.getBigDecimal("importo"));
                Timestamp t = rs.getTimestamp("data_pagamento");
                p.setDataPagamento(t == null ? null : t.toLocalDateTime());
                p.setMetodo(MetodoPagamento.Tipo.valueOf(rs.getString("metodo")));
                p.setRiferimento(rs.getString("riferimento"));
                return p;
            }
        }
    }
}
