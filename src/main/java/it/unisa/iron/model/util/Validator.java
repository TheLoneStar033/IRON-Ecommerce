package it.unisa.iron.model.util;

import java.util.regex.Pattern;

/**
 * Server-side input rules. The same regular expressions are repeated in
 * js/registrazione.js for instant feedback, but the server check is the one
 * that counts: client-side validation can always be bypassed.
 */
public final class Validator {

    public static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    /** 3-50 chars: letters, digits, dot, underscore. */
    public static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._]{3,50}$");
    /** 1-80 chars: letters (accents included), spaces, apostrophes, hyphens. */
    public static final Pattern NOME = Pattern.compile("^[\\p{L}' -]{1,80}$");
    /** 8-128 chars with at least one letter and one digit. */
    public static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d).{8,128}$");

    public static final int EMAIL_MAX = 255;

    // ---- shipping address
    public static final Pattern VIA = Pattern.compile("^[\\p{L}0-9'.,/ -]{2,150}$");
    public static final Pattern CIVICO = Pattern.compile("^[0-9]{1,5}[A-Za-z]?(/[0-9A-Za-z]{1,3})?$");
    public static final Pattern CAP = Pattern.compile("^[0-9]{5}$");
    public static final Pattern CITTA = Pattern.compile("^[\\p{L}' .-]{2,100}$");
    public static final Pattern PROVINCIA = Pattern.compile("^[A-Za-z]{2}$");
    public static final Pattern CELLULARE = Pattern.compile("^\\+?[0-9 ]{6,20}$");

    // ---- payment (simulated: only masked data is stored)
    public static final Pattern TITOLARE = Pattern.compile("^[\\p{L}' .-]{2,160}$");
    public static final Pattern SCADENZA = Pattern.compile("^(0[1-9]|1[0-2])/([0-9]{2}|[0-9]{4})$");
    public static final Pattern CVV = Pattern.compile("^[0-9]{3,4}$");

    private Validator() {
    }

    public static boolean matches(Pattern p, String s) {
        return s != null && p.matcher(s).matches();
    }

    /** Card number: 13-19 digits (spaces/dashes ignored) passing the Luhn checksum. */
    public static boolean isNumeroCarta(String s) {
        String digits = soloCifre(s);
        if (digits.length() < 13 || digits.length() > 19) {
            return false;
        }
        int sum = 0;
        boolean doppio = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (doppio) {
                d *= 2;
                if (d > 9) {
                    d -= 9;
                }
            }
            sum += d;
            doppio = !doppio;
        }
        return sum % 10 == 0;
    }

    /** Removes spaces and dashes; returns "" if anything else is not a digit. */
    public static String soloCifre(String s) {
        if (s == null) {
            return "";
        }
        String d = s.replace(" ", "").replace("-", "");
        return d.matches("[0-9]*") ? d : "";
    }

    /**
     * Accepts MM/YY or MM/YYYY.
     * @return the expiry normalised to MM/YYYY, or null if invalid or already expired
     */
    public static String normalizzaScadenza(String s, java.time.LocalDate oggi) {
        if (!matches(SCADENZA, s)) {
            return null;
        }
        int mese = Integer.parseInt(s.substring(0, 2));
        String a = s.substring(3);
        int anno = a.length() == 2 ? 2000 + Integer.parseInt(a) : Integer.parseInt(a);
        java.time.YearMonth scadenza = java.time.YearMonth.of(anno, mese);
        if (scadenza.isBefore(java.time.YearMonth.from(oggi)) || anno > oggi.getYear() + 20) {
            return null;
        }
        return String.format("%02d/%d", mese, anno);
    }

    public static boolean isEmail(String s) {
        return s != null && s.length() <= EMAIL_MAX && EMAIL.matcher(s).matches();
    }

    public static boolean isUsername(String s) {
        return s != null && USERNAME.matcher(s).matches();
    }

    public static boolean isNome(String s) {
        return s != null && NOME.matcher(s).matches();
    }

    public static boolean isPassword(String s) {
        return s != null && PASSWORD.matcher(s).matches();
    }

    /** Trims; null becomes "". */
    public static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    /** Emails are stored and compared in lower case. */
    public static String cleanEmail(String s) {
        return clean(s).toLowerCase(java.util.Locale.ROOT);
    }
}
