package it.unisa.iron.model.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Cifratura delle password con SHA-256 (MessageDigest del JDK).
 * Nel database salviamo solo l'hash (64 caratteri esadecimali), mai la password in chiaro.
 * Al login si calcola l'hash della password inserita e lo si confronta con quello salvato.
 */
public final class PasswordUtil {

    private PasswordUtil() {
    }

    /** Restituisce l'hash SHA-256 della password, in esadecimale (64 caratteri). */
    public static String hash(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 non disponibile", e);
        }
    }

    /** true se la password inserita corrisponde all'hash salvato nel database. */
    public static boolean verifica(String password, String hashSalvato) {
        return password != null && hashSalvato != null && hash(password).equals(hashSalvato.trim());
    }
}
