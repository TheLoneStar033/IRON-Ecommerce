package it.unisa.iron.model.dao;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

/**
 * Single access point to the Tomcat-managed connection pool (JNDI "jdbc/iron",
 * configured in META-INF/context.xml). Connections obtained from the DataSource
 * must be closed with try-with-resources: close() returns them to the pool.
 */
public final class DBConnection {

    private static final String JNDI_NAME = "jdbc/iron";
    private static DataSource dataSource;

    private DBConnection() {
    }

    public static synchronized DataSource getDataSource() {
        if (dataSource == null) {
            try {
                Context env = (Context) new InitialContext().lookup("java:comp/env");
                dataSource = (DataSource) env.lookup(JNDI_NAME);
            } catch (NamingException e) {
                throw new IllegalStateException(
                        "DataSource " + JNDI_NAME + " not found: check META-INF/context.xml", e);
            }
        }
        return dataSource;
    }
}
