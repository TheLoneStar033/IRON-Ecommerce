package it.unisa.iron.control.admin;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;

import it.unisa.iron.control.SessionKeys;
import it.unisa.iron.model.Categoria;
import it.unisa.iron.model.Prodotto;
import it.unisa.iron.model.dao.ProdottoDAO;
import it.unisa.iron.model.util.Validator;

/**
 * Gestione prodotti dell'amministratore (protetta da AdminFilter su /admin/*).
 *
 * GET  /admin/prodotti                         elenco prodotti
 * GET  /admin/prodotti?azione=nuovo            form vuoto
 * GET  /admin/prodotti?azione=modifica&amp;id=5    form con i dati del prodotto
 * POST action=salva (multipart/form-data)      crea o modifica, con immagine facoltativa
 * POST action=elimina                          eliminazione "soft" (is_deleted = TRUE)
 *
 * Le immagini vengono salvate nella cartella images/ della webapp
 * (getServletContext().getRealPath), con un nome casuale; nel database va il
 * percorso, es. "images/3f2a....png".
 */
@WebServlet("/admin/prodotti")
@MultipartConfig(maxFileSize = 2 * 1024 * 1024, maxRequestSize = 3 * 1024 * 1024)   // immagine max 2 MB
public class ProdottiAdminServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String FORM = "/admin/prodotto-form.jsp";
    private static final String CARTELLA_IMMAGINI = "images";

    /** Aliquote IVA proposte nel form. */
    public static final List<BigDecimal> ALIQUOTE_IVA = Collections.unmodifiableList(Arrays.asList(
            new BigDecimal("22.00"), new BigDecimal("10.00"), new BigDecimal("5.00"),
            new BigDecimal("4.00"), new BigDecimal("0.00")));

    /** Tipi di immagine accettati -> estensione del file salvato. */
    private static final Map<String, String> TIPI_IMMAGINE = new HashMap<>();
    static {
        TIPI_IMMAGINE.put("image/jpeg", "jpg");
        TIPI_IMMAGINE.put("image/png", "png");
        TIPI_IMMAGINE.put("image/gif", "gif");
        TIPI_IMMAGINE.put("image/webp", "webp");
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String azione = request.getParameter("azione");
        try {
            if ("nuovo".equals(azione)) {
                mostraForm(request, response, new Prodotto(), new HashMap<String, String>());
                return;
            }
            if ("modifica".equals(azione)) {
                Prodotto p = caricaModificabile(request.getParameter("id"));
                if (p == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                mostraForm(request, response, p, new HashMap<String, String>());
                return;
            }
            request.setAttribute("prodotti", new ProdottoDAO().doRetrieveAll("id_prodotto"));
        } catch (SQLException e) {
            throw new ServletException("Errore nel caricamento dei prodotti", e);
        }
        request.getRequestDispatcher("/admin/prodotti.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String lista = request.getContextPath() + "/admin/prodotti";
        String contentType = request.getContentType();
        boolean multipart = contentType != null && contentType.toLowerCase().startsWith("multipart/form-data");
        if (multipart) {
            try {
                request.getParts();   // se il file supera i 2 MB qui viene lanciata IllegalStateException
            } catch (IllegalStateException e) {
                request.getSession().setAttribute(SessionKeys.FLASH_ERROR,
                        "L'immagine supera il limite di 2 MB: il prodotto non è stato salvato.");
                response.sendRedirect(lista);
                return;
            }
        }

        String action = request.getParameter("action");
        try {
            if ("salva".equals(action) && multipart) {
                salva(request, response);
                return;
            } else if ("elimina".equals(action)) {
                elimina(request);
            } else {
                request.getSession().setAttribute(SessionKeys.FLASH_ERROR, "Operazione non valida.");
            }
        } catch (SQLException e) {
            throw new ServletException("Errore durante il salvataggio", e);
        }
        response.sendRedirect(lista);
    }

    // ------------------------------------------------------------------ salvataggio

    private void salva(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, SQLException {
        Map<String, String> errori = new HashMap<>();
        String idParam = request.getParameter("id");
        boolean nuovo = idParam == null || idParam.isEmpty();

        Prodotto p;
        if (nuovo) {
            p = new Prodotto();
        } else {
            p = caricaModificabile(idParam);
            if (p == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
        }
        String immagineVecchia = p.getImmagine();

        // ---- campi del form (il bean si riempie anche se non validi, per rimostrarli nel form)
        String nome = Validator.clean(request.getParameter("nome"));
        p.setNome(nome);
        if (nome.isEmpty() || nome.length() > 150) {
            errori.put("nome", "Inserisci un nome (massimo 150 caratteri).");
        }
        String descr = Validator.clean(request.getParameter("descrizione"));
        p.setDescrizione(descr.isEmpty() ? null : descr);
        if (descr.length() > 5000) {
            errori.put("descrizione", "La descrizione può avere al massimo 5000 caratteri.");
        }

        String cat = request.getParameter("categoria");
        p.setIdCategoria(null);
        if (cat != null && !cat.isEmpty()) {
            Integer idCat = parseInt(cat);
            if (idCat == null || trovaCategoria(idCat) == null) {
                errori.put("categoria", "Categoria non valida.");
            } else {
                p.setIdCategoria(idCat);
            }
        }

        String prezzoTxt = Validator.clean(request.getParameter("prezzo"));
        BigDecimal prezzo = parsePrezzo(prezzoTxt);
        if (prezzo == null) {
            errori.put("prezzo", "Prezzo non valido: usa un numero come 549,00 (da 0,01 a 999.999,99).");
            request.setAttribute("prezzoDigitato", prezzoTxt);
        } else {
            p.setPrezzo(prezzo);
        }

        BigDecimal iva = null;
        try {
            iva = new BigDecimal(Validator.clean(request.getParameter("iva"))).setScale(2);
        } catch (NumberFormatException | ArithmeticException e) {
            // gestito qui sotto
        }
        if (iva == null || !ALIQUOTE_IVA.contains(iva)) {
            errori.put("iva", "Scegli un'aliquota IVA.");
        } else {
            p.setIva(iva);
        }

        Integer disp = parseInt(Validator.clean(request.getParameter("disponibilita")));
        if (disp == null || disp < 0 || disp > 100_000) {
            errori.put("disponibilita", "Disponibilità non valida (numero intero da 0 a 100000).");
        } else {
            p.setDisponibilita(disp);
        }

        // ---- immagine (facoltativa): si controlla il tipo dichiarato dal browser
        Part file = request.getPart("immagine");
        boolean haFile = file != null && file.getSize() > 0;
        String estensione = haFile ? TIPI_IMMAGINE.get(file.getContentType()) : null;
        if (haFile && estensione == null) {
            errori.put("immagine", "Il file deve essere un'immagine JPEG, PNG, GIF o WebP.");
        }

        if (!errori.isEmpty()) {
            request.setAttribute(SessionKeys.FORM_ERROR, "Controlla i campi evidenziati: il prodotto non è stato salvato.");
            mostraForm(request, response, p, errori);
            return;
        }

        if (haFile) {
            p.setImmagine(salvaImmagine(file, estensione));
        } else if (request.getParameter("rimuovi_immagine") != null) {
            p.setImmagine(null);
        }

        new ProdottoDAO().doSaveOrUpdate(p);

        // la vecchia immagine si cancella solo dopo aver salvato quella nuova nel database
        if (immagineVecchia != null && !immagineVecchia.equals(p.getImmagine())) {
            eliminaImmagine(immagineVecchia);
        }
        request.getSession().setAttribute(SessionKeys.FLASH_SUCCESS, nuovo
                ? "Prodotto \u201C" + p.getNome() + "\u201D aggiunto al catalogo."
                : "Prodotto \u201C" + p.getNome() + "\u201D aggiornato.");
        response.sendRedirect(request.getContextPath() + "/admin/prodotti");
    }

    private void elimina(HttpServletRequest request) throws SQLException {
        Integer id = parseInt(request.getParameter("id"));
        if (id == null) {
            request.getSession().setAttribute(SessionKeys.FLASH_ERROR, "Prodotto non valido.");
            return;
        }
        boolean ok = new ProdottoDAO().doDelete(id);
        request.getSession().setAttribute(ok ? SessionKeys.FLASH_SUCCESS : SessionKeys.FLASH_ERROR,
                ok ? "Prodotto eliminato dal catalogo." : "Prodotto non trovato o già eliminato.");
    }

    // ------------------------------------------------------------------ immagini

    /**
     * Salva il file nella cartella images/ della webapp con un nome casuale
     * (così due file "foto.jpg" non si sovrascrivono) e restituisce il percorso per il DB.
     */
    private String salvaImmagine(Part file, String estensione) throws IOException {
        File cartella = new File(getServletContext().getRealPath("/" + CARTELLA_IMMAGINI));
        if (!cartella.exists()) {
            cartella.mkdirs();
        }
        String nomeFile = UUID.randomUUID() + "." + estensione;
        file.write(new File(cartella, nomeFile).getAbsolutePath());
        return CARTELLA_IMMAGINI + "/" + nomeFile;
    }

    /** Cancella un'immagine caricata in precedenza (solo se è nella cartella images/). */
    private void eliminaImmagine(String percorso) {
        if (!percorso.startsWith(CARTELLA_IMMAGINI + "/") || percorso.contains("..")) {
            return;
        }
        File f = new File(getServletContext().getRealPath("/" + percorso));
        if (f.isFile()) {
            f.delete();
        }
    }

    // ------------------------------------------------------------------ metodi di supporto

    private void mostraForm(HttpServletRequest request, HttpServletResponse response,
                            Prodotto p, Map<String, String> errori) throws ServletException, IOException {
        request.setAttribute("prodotto", p);
        request.setAttribute("errori", errori);
        request.setAttribute("aliquote", ALIQUOTE_IVA);
        request.getRequestDispatcher(FORM).forward(request, response);
    }

    /** Il prodotto se esiste e non è eliminato, altrimenti null. */
    private static Prodotto caricaModificabile(String id) throws SQLException {
        Integer n = parseInt(id);
        if (n == null) {
            return null;
        }
        Prodotto p = new ProdottoDAO().doRetrieveByKey(n);
        return (p == null || p.isEliminato()) ? null : p;
    }

    private Categoria trovaCategoria(int id) {
        @SuppressWarnings("unchecked")
        List<Categoria> categorie = (List<Categoria>) getServletContext().getAttribute(SessionKeys.CATEGORIE);
        if (categorie != null) {
            for (Categoria c : categorie) {
                if (c.getIdCategoria() == id) {
                    return c;
                }
            }
        }
        return null;
    }

    /** Accetta "549", "549,9", "549.90", "1.234,50"; da 0,01 a 999.999,99 con al massimo 2 decimali. */
    static BigDecimal parsePrezzo(String s) {
        if (s == null || !s.matches("^[0-9]{1,3}(\\.?[0-9]{3})*([.,][0-9]{1,2})?$")) {
            return null;
        }
        String norm = s;
        if (norm.contains(",")) {
            norm = norm.replace(".", "").replace(',', '.');        // formato italiano: 1.234,50
        } else if (norm.matches("^[0-9]{1,3}(\\.[0-9]{3})+$")) {
            norm = norm.replace(".", "");                           // 1.234 = migliaia
        }
        try {
            BigDecimal v = new BigDecimal(norm).setScale(2);
            return (v.compareTo(new BigDecimal("0.01")) < 0 || v.compareTo(new BigDecimal("999999.99")) > 0) ? null : v;
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    private static Integer parseInt(String s) {
        try {
            return s == null ? null : Integer.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
