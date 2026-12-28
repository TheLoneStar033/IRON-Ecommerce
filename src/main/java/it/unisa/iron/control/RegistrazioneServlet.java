package it.unisa.iron.control;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import it.unisa.iron.model.Utente;
import it.unisa.iron.model.dao.UtenteDAO;
import it.unisa.iron.model.util.PasswordUtil;
import it.unisa.iron.model.util.Validator;

/**
 * Sign-up. GET shows the form; POST validates every field on the server,
 * stores the user with a salted password hash, logs them in and redirects
 * (Post/Redirect/Get). On errors it forwards back to the form with one inline
 * message per field and the values already typed (passwords excluded).
 */
@WebServlet("/registrazione")
public class RegistrazioneServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;
    private static final String VIEW = "/WEB-INF/views/registrazione.jsp";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.UTENTE) != null) {
            response.sendRedirect(request.getContextPath() + "/home");   // already logged in
            return;
        }
        request.getRequestDispatcher(VIEW).forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String nome = Validator.clean(request.getParameter("nome"));
        String cognome = Validator.clean(request.getParameter("cognome"));
        String username = Validator.clean(request.getParameter("username"));
        String email = Validator.cleanEmail(request.getParameter("email"));
        String password = request.getParameter("password");
        String conferma = request.getParameter("conferma");

        Map<String, String> valori = new HashMap<>();
        valori.put("nome", nome);
        valori.put("cognome", cognome);
        valori.put("username", username);
        valori.put("email", email);

        Map<String, String> errori = new HashMap<>();
        if (!Validator.isNome(nome)) {
            errori.put("nome", "Inserisci un nome valido (solo lettere, max 80 caratteri).");
        }
        if (!Validator.isNome(cognome)) {
            errori.put("cognome", "Inserisci un cognome valido (solo lettere, max 80 caratteri).");
        }
        if (!Validator.isUsername(username)) {
            errori.put("username", "Da 3 a 50 caratteri: lettere, numeri, punto o trattino basso.");
        }
        if (!Validator.isEmail(email)) {
            errori.put("email", "Inserisci un indirizzo email valido.");
        }
        if (!Validator.isPassword(password)) {
            errori.put("password", "Almeno 8 caratteri, con almeno una lettera e un numero.");
        }
        if (password == null || !password.equals(conferma)) {
            errori.put("conferma", "Le password non coincidono.");
        }

        UtenteDAO dao = new UtenteDAO();
        try {
            if (!errori.containsKey("email") && dao.isEmailRegistrata(email)) {
                errori.put("email", "Questa email è già registrata.");
            }
            if (!errori.containsKey("username") && dao.isUsernameRegistrato(username)) {
                errori.put("username", "Questo username è già in uso.");
            }
            if (!errori.isEmpty()) {
                showErrors(request, response, valori, errori);
                return;
            }

            Utente utente = new Utente();
            utente.setNome(nome);
            utente.setCognome(cognome);
            utente.setUsername(username);
            utente.setEmail(email);
            utente.setAdmin(false);
            String salt = PasswordUtil.newSalt();
            utente.setPasswordSalt(salt);
            utente.setPasswordHash(PasswordUtil.hash(password, salt));
            dao.doSave(utente);

            utente.clearCredentials();
            HttpSession session = request.getSession();
            request.changeSessionId();                 // new identity -> new session id
            session.setAttribute(SessionKeys.UTENTE, utente);
            session.setAttribute(SessionKeys.FLASH_SUCCESS,
                    "Registrazione completata. Benvenuto su IRON, " + utente.getNome() + "!");
            // a guest sent to sign up from checkout goes straight back to checkout
            String target = SessionKeys.prendiPagina(request);
            response.sendRedirect(target != null ? target : request.getContextPath() + "/home");

        } catch (SQLIntegrityConstraintViolationException e) {
            // someone registered the same email/username between our check and the INSERT
            errori.put("email", "Email o username già registrati. Riprova.");
            showErrors(request, response, valori, errori);
        } catch (SQLException e) {
            throw new ServletException("Errore durante la registrazione", e);
        }
    }

    private void showErrors(HttpServletRequest request, HttpServletResponse response,
                            Map<String, String> valori, Map<String, String> errori)
            throws ServletException, IOException {
        request.setAttribute("valori", valori);
        request.setAttribute("errori", errori);
        request.setAttribute(SessionKeys.FORM_ERROR, "Correggi i campi evidenziati.");
        request.getRequestDispatcher(VIEW).forward(request, response);
    }
}
