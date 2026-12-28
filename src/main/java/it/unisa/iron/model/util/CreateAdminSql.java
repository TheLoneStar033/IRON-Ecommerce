package it.unisa.iron.model.util;

/**
 * Strumento da riga di comando (non fa parte del sito): stampa la INSERT per
 * creare un amministratore, con la password già cifrata in SHA-256.
 *
 * Uso in Eclipse: Run As > Java Application, con gli argomenti
 *   username email password nome cognome
 */
public final class CreateAdminSql {

    private CreateAdminSql() {
    }

    public static void main(String[] args) {
        if (args.length != 5) {
            System.err.println("Uso: CreateAdminSql <username> <email> <password> <nome> <cognome>");
            System.exit(1);
        }
        System.out.printf(
                "INSERT INTO utente (username, email, password_hash, nome, cognome, is_admin)%n"
                        + "VALUES ('%s', '%s', '%s', '%s', '%s', TRUE);%n",
                sql(args[0]), sql(args[1]), PasswordUtil.hash(args[2]), sql(args[3]), sql(args[4]));
    }

    /** Raddoppia gli apici, per non rompere la stringa SQL. */
    private static String sql(String s) {
        return s.replace("'", "''");
    }
}
