package it.unisa.iron.control;

import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;

import it.unisa.iron.model.Categoria;
import it.unisa.iron.model.dao.CategoriaDAO;

/**
 * Loads the category list once at startup (application scope) so nav.jsp can
 * render the menu without any database access from the view.
 * Call refreshCategorie() after an admin changes categories.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        refreshCategorie(sce.getServletContext());
    }

    public static void refreshCategorie(ServletContext ctx) {
        List<Categoria> categorie;
        try {
            categorie = new CategoriaDAO().doRetrieveAll();
        } catch (SQLException | IllegalStateException e) {
            LOG.log(Level.SEVERE, "Cannot load categories (is MySQL running and context.xml correct?)", e);
            categorie = Collections.emptyList();
        }
        ctx.setAttribute(SessionKeys.CATEGORIE, categorie);
    }
}
