package it.unisa.iron.model.util;

/**
 * Command-line helper (not deployed logic): prints the INSERT for the first admin
 * account, hashed with the same algorithm the web app uses.
 *
 * Usage (Eclipse: Run As > Java Application, with program arguments):
 *   username email password nome cognome
 */
public final class CreateAdminSql {

    private CreateAdminSql() {
    }

    public static void main(String[] args) {
        if (args.length != 5) {
            System.err.println("Usage: CreateAdminSql <username> <email> <password> <nome> <cognome>");
            System.exit(1);
        }
        String salt = PasswordUtil.newSalt();
        String hash = PasswordUtil.hash(args[2], salt);
        System.out.printf(
                "INSERT INTO utente (username, email, password_hash, password_salt, nome, cognome, is_admin)%n"
                        + "VALUES ('%s', '%s', '%s', '%s', '%s', '%s', TRUE);%n",
                sql(args[0]), sql(args[1]), hash, salt, sql(args[3]), sql(args[4]));
    }

    private static String sql(String s) {
        return s.replace("'", "''");
    }
}
