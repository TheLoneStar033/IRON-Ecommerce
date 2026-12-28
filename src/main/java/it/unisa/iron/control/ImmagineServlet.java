package it.unisa.iron.control;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.model.util.ImmaginiStore;

/**
 * Serves uploaded product images: /immagini/&lt;uuid&gt;.jpg|png|gif|webp.
 * Only names created by ImmaginiStore are accepted, so no other file on the
 * server can be read (no "../" path tricks). Sends bytes, never HTML.
 */
@WebServlet("/immagini/*")
public class ImmagineServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String info = request.getPathInfo();
        String nome = info == null ? null : info.substring(1);
        Path file = ImmaginiStore.get(getServletContext()).risolvi(nome);
        if (file == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(ImmaginiStore.contentType(nome));
        response.setContentLengthLong(Files.size(file));
        response.setHeader("Cache-Control", "public, max-age=86400");
        response.setHeader("X-Content-Type-Options", "nosniff");
        Files.copy(file, response.getOutputStream());
    }
}
