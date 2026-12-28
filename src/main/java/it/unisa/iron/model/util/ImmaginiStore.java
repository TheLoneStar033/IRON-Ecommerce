package it.unisa.iron.model.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.servlet.ServletContext;

/**
 * Stores uploaded product images in a folder OUTSIDE the web application, so
 * they survive redeploys and Eclipse "Clean" (files written inside the
 * deployed webapp are lost every time it is republished).
 *
 * Folder: system property "iron.uploadDir", else context-param "iron.uploadDir"
 * in web.xml, else &lt;user home&gt;/iron-uploads. Images are served by
 * ImmagineServlet at /immagini/&lt;file&gt;; prodotto.immagine stores
 * "immagini/&lt;file&gt;" so the JSPs can print ctx + "/" + immagine.
 *
 * Only JPEG, PNG, GIF and WebP are accepted, checked on the file's first bytes
 * (not on the name or the browser-declared type, which can be faked). File
 * names are random UUIDs: the user's file name is never used on disk.
 */
public final class ImmaginiStore {

    public static final String URL_PREFIX = "immagini/";
    /** UUID + allowed extension: anything else is never read from disk. */
    public static final Pattern NOME_VALIDO = Pattern.compile("^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|png|gif|webp)$");

    private static final String ATTR = ImmaginiStore.class.getName();
    private final Path dir;

    private ImmaginiStore(Path dir) {
        this.dir = dir;
    }

    /** One instance per web application, created on first use. */
    public static synchronized ImmaginiStore get(ServletContext ctx) throws IOException {
        ImmaginiStore s = (ImmaginiStore) ctx.getAttribute(ATTR);
        if (s == null) {
            String d = System.getProperty("iron.uploadDir");
            if (d == null || d.trim().isEmpty()) {
                d = ctx.getInitParameter("iron.uploadDir");
            }
            if (d == null || d.trim().isEmpty()) {
                d = Paths.get(System.getProperty("user.home"), "iron-uploads").toString();
            }
            Path p = Paths.get(d).toAbsolutePath().normalize();
            Files.createDirectories(p);
            s = new ImmaginiStore(p);
            ctx.setAttribute(ATTR, s);
            ctx.log("IRON product images folder: " + p);
        }
        return s;
    }

    /**
     * Saves the image and returns the value for prodotto.immagine ("immagini/uuid.ext").
     *
     * @param header the first bytes of the file (at least 12)
     * @return null if the bytes are not a supported image
     */
    public String salva(byte[] header, InputStream contenuto) throws IOException {
        String ext = estensione(header);
        if (ext == null) {
            return null;
        }
        String nome = UUID.randomUUID() + "." + ext;
        Files.copy(contenuto, dir.resolve(nome), StandardCopyOption.REPLACE_EXISTING);
        return URL_PREFIX + nome;
    }

    /** Deletes a stored image (value of prodotto.immagine); ignores anything not created by salva. */
    public void elimina(String immagine) {
        Path p = risolvi(immagine == null ? null : immagine.replaceFirst("^" + URL_PREFIX, ""));
        if (p != null) {
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {
                // a leftover file is harmless
            }
        }
    }

    /** @return the file for a served name, or null if the name is not one of ours or does not exist */
    public Path risolvi(String nome) {
        if (nome == null || !NOME_VALIDO.matcher(nome).matches()) {
            return null;
        }
        Path p = dir.resolve(nome).normalize();
        return p.startsWith(dir) && Files.isRegularFile(p) ? p : null;
    }

    public static String contentType(String nome) {
        if (nome.endsWith(".png")) return "image/png";
        if (nome.endsWith(".gif")) return "image/gif";
        if (nome.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    /**
     * Recognises the format from the file signature ("magic bytes").
     * @return "jpg", "png", "gif", "webp", or null if not a supported image
     */
    public static String estensione(byte[] h) {
        if (h == null || h.length < 12) {
            return null;
        }
        if ((h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return "jpg";
        if ((h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') return "png";
        if (h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8') return "gif";
        if (h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') return "webp";
        return null;
    }
}
