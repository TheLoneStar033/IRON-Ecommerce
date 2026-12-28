package it.unisa.iron.control.api;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import it.unisa.iron.model.dao.UtenteDAO;
import it.unisa.iron.model.util.JsonUtil;
import it.unisa.iron.model.util.Validator;

/**
 * AJAX endpoint (Fetch API) for the registration form: tells whether an
 * email or username is valid and still free. Answers JSON only, never HTML.
 *
 *   GET /api/disponibilita?campo=email&amp;valore=mario@example.com
 *   -> {"campo":"email","valido":true,"disponibile":false,"messaggio":"Questa email è già registrata."}
 */
@WebServlet("/api/disponibilita")
public class DisponibilitaServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String campo = request.getParameter("campo");
        boolean isEmail = "email".equals(campo);
        if (!isEmail && !"username".equals(campo)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String valore = isEmail ? Validator.cleanEmail(request.getParameter("valore"))
                                : Validator.clean(request.getParameter("valore"));
        boolean valido = isEmail ? Validator.isEmail(valore) : Validator.isUsername(valore);
        boolean disponibile = false;
        String messaggio;

        if (!valido) {
            messaggio = isEmail ? "Inserisci un indirizzo email valido."
                                : "Da 3 a 50 caratteri: lettere, numeri, punto o trattino basso.";
        } else {
            try {
                UtenteDAO dao = new UtenteDAO();
                disponibile = isEmail ? !dao.isEmailRegistrata(valore) : !dao.isUsernameRegistrato(valore);
            } catch (SQLException e) {
                throw new ServletException("Errore nel controllo di disponibilità", e);
            }
            if (disponibile) {
                messaggio = isEmail ? "Email disponibile." : "Username disponibile.";
            } else {
                messaggio = isEmail ? "Questa email è già registrata." : "Questo username è già in uso.";
            }
        }

        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        try (PrintWriter out = response.getWriter()) {
            out.print("{\"campo\":" + JsonUtil.quote(campo)
                    + ",\"valido\":" + valido
                    + ",\"disponibile\":" + disponibile
                    + ",\"messaggio\":" + JsonUtil.quote(messaggio) + "}");
        }
    }
}
