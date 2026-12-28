package it.unisa.iron.model.dao;

import java.sql.SQLException;
import java.util.List;

/**
 * Standard CRUD contract for every DAO of the project.
 *
 * @param <T> bean type
 * @param <K> primary key type
 */
public interface GenericDAO<T, K> {

    /** INSERT; generated keys are written back into the bean. */
    void doSave(T bean) throws SQLException;

    /** INSERT if the bean has no id yet, UPDATE otherwise. */
    void doSaveOrUpdate(T bean) throws SQLException;

    /** @return true if a row was deleted (or soft-deleted). */
    boolean doDelete(K key) throws SQLException;

    /** @return the bean, or null if not found. */
    T doRetrieveByKey(K key) throws SQLException;

    /**
     * Retrieves the rows matching a parameterised condition.
     * The condition is written by the developer and must use '?' placeholders,
     * e.g. doRetrieveByCond("id_categoria = ? AND prezzo &lt;= ?", 3, 500).
     * NEVER build it from user input: user values go in params only.
     */
    List<T> doRetrieveByCond(String condition, Object... params) throws SQLException;

    /**
     * @param order an ORDER BY clause from the DAO's whitelist, or null for the default.
     */
    List<T> doRetrieveAll(String order) throws SQLException;
}
