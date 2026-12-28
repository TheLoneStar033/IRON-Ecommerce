package it.unisa.iron.control.admin;

import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import it.unisa.iron.model.util.ImmaginiStore;
import it.unisa.iron.model.util.Validator;

/**
 * Admin product management (protected by AdminFilter on /admin/*).
 *
 * GET  /admin/prodotti                    product list
 * GET  /admin/prodotti?azione=nuovo       empty form
 * GET  /admin/prodotti?azione=modifica&amp;id=5  form filled with the product
 * POST action=salva (multipart/form-data) creates or updates, with optional image
 * POST action=elimina                     soft delete (is_deleted = TRUE)
 * Every POST ends with a redirect (Post/Redirect/Get) and an inline message;
 * a form with errors is shown again with one message per field.
 *
 * Image upload uses the standard Servlet 3 Part API (no external library).
 */
@WebServlet("/admin/prodotti")
@MultipartConfig(maxFileSize = ProdottiAdminServlet.MAX_IMMAGINE, maxRequestSize = ProdottiAdminServlet.MAX_IMMAGINE + 100_000)
public class ProdottiAdminServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    static final int MAX_IMMAGINE = 2 * 1024 * 1024;   // 2 MB
    private static final String FORM = "/admin/prodotto-form.jsp";

    /** Italian VAT rates offered in the form. */
    public static final List<BigDecimal> ALIQUOTE_IVA = Collections.unmodifiableList(Arrays.asList(
            new BigDecimal("22.00"), new BigDecimal("10.00"), new BigDecimal("5.00"),
            new BigDecimal("4.00"), new BigDecimal("0.00")));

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
        boolean multipart = request.getContentType() != null
                && request.getContentType().toLowerCase().startsWith("multipart/form-data");
        if (multipart) {
            try {
                request.getParts();   // parse now: a too-large file must become an inline error, not a 500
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

    // ------------------------------------------------------------------ save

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

        // ---- fields (the bean is filled even when invalid, so the form shows what was typed)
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
            // handled below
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

        // ---- image (optional): validated on its content, stored only if everything else is valid
        Part file = request.getPart("immagine");
        boolean haFile = file != null && file.getSize() > 0;
        boolean rimuovi = request.getParameter("rimuovi_immagine") != null;
        byte[] header = null;
        PushbackInputStream in = null;
        if (haFile) {
            in = new PushbackInputStream(file.getInputStream(), 12);
            header = new byte[12];
            int letti = leggi(in, header);
            in.unread(header, 0, letti);
            if (letti < 12 || ImmaginiStore.estensione(header) == null) {
                errori.put("immagine", "Il file non è un'immagine JPEG, PNG, GIF o WebP valida.");
            }
        }

        if (!errori.isEmpty()) {
            if (in != null) {
                in.close();
            }
            request.setAttribute(SessionKeys.FORM_ERROR, "Controlla i campi evidenziati: il prodotto non è stato salvato.");
            mostraForm(request, response, p, errori);
            return;
        }

        ImmaginiStore store = ImmaginiStore.get(getServletContext());
        if (haFile) {
            try (InputStream contenuto = in) {
                p.setImmagine(store.salva(header, contenuto));
            }
        } else if (rimuovi) {
            p.setImmagine(null);
        }

        new ProdottoDAO().doSaveOrUpdate(p);

        // the old file is removed only after the DB points to the new one
        if (immagineVecchia != null && !immagineVecchia.equals(p.getImmagine())) {
            store.elimina(immagineVecchia);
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

    // ------------------------------------------------------------------ helpers

    private void mostraForm(HttpServletRequest request, HttpServletResponse response,
                            Prodotto p, Map<String, String> errori) throws ServletException, IOException {
        request.setAttribute("prodotto", p);
        request.setAttribute("errori", errori);
        request.setAttribute("aliquote", ALIQUOTE_IVA);
        request.getRequestDispatcher(FORM).forward(request, response);
    }

    /** @return the product if it exists and is not deleted, otherwise null */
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

    /** Accepts "549", "549,9", "549.90", "1.234,50"; 0.01 to 999999.99, at most 2 decimals. */
    static BigDecimal parsePrezzo(String s) {
        if (s == null || !s.matches("^[0-9]{1,3}(\\.?[0-9]{3})*([.,][0-9]{1,2})?$")) {
            return null;
        }
        String norm = s;
        if (norm.contains(",")) {
            norm = norm.replace(".", "").replace(',', '.');        // Italian: 1.234,50
        } else if (norm.matches("^[0-9]{1,3}(\\.[0-9]{3})+$")) {
            norm = norm.replace(".", "");                           // 1.234 = thousands
        }
        try {
            BigDecimal v = new BigDecimal(norm).setScale(2);
            return (v.compareTo(new BigDecimal("0.01")) < 0 || v.compareTo(new BigDecimal("999999.99")) > 0) ? null : v;
        } catch (NumberFormatException | ArithmeticException e) {
            return null;
        }
    }

    private static int leggi(InputStream in, byte[] buf) throws IOException {
        int tot = 0;
        while (tot < buf.length) {
            int n = in.read(buf, tot, buf.length - tot);
            if (n < 0) {
                break;
            }
            tot += n;
        }
        return tot;
    }

    private static Integer parseInt(String s) {
        try {
            return s == null ? null : Integer.valueOf(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
