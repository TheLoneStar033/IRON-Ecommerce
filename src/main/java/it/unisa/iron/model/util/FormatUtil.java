package it.unisa.iron.model.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import it.unisa.iron.model.Ordine;

/** Display formatting used by the JSPs. */
public final class FormatUtil {

    private static final Locale IT = Locale.ITALY;
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy", IT);
    private static final DateTimeFormatter DATA_ORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", IT);
    private static final DateTimeFormatter DATA_ESTESA = DateTimeFormatter.ofPattern("EEEE d MMMM", IT);

    private FormatUtil() {
    }

    /** 1234.5 -> "1.234,50 €" */
    public static String euro(BigDecimal value) {
        if (value == null) {
            return "";
        }
        DecimalFormat f = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(IT));
        return f.format(value.setScale(2, RoundingMode.HALF_UP)) + " €";
    }

    /** 22.00 -> "22%", 4.50 -> "4,5%" */
    public static String percentuale(BigDecimal value) {
        if (value == null) {
            return "";
        }
        DecimalFormat f = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(IT));
        return f.format(value) + "%";
    }

    public static String data(LocalDate d) {
        return d == null ? "" : DATA.format(d);
    }

    public static String data(LocalDateTime d) {
        return d == null ? "" : DATA.format(d);
    }

    public static String dataOra(LocalDateTime d) {
        return d == null ? "" : DATA_ORA.format(d);
    }

    /** "giovedì 31 dicembre" */
    public static String dataEstesa(LocalDate d) {
        return d == null ? "" : DATA_ESTESA.format(d);
    }

    public static String stato(Ordine.Stato s) {
        if (s == null) {
            return "";
        }
        switch (s) {
            case IN_ELABORAZIONE: return "In elaborazione";
            case SPEDITO: return "Spedito";
            case CONSEGNATO: return "Consegnato";
            default: return "Annullato";
        }
    }
}
