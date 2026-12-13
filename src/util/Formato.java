package util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Cómo se muestran pesos, fechas y horas en pantalla ("$ 45.000", "15/12/2026", "08:30"). */
public final class Formato {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DecimalFormat PESOS =
            new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es-CO")));

    private Formato() { }

    /** 45000 → "$ 45.000". Los centavos se redondean solo para mostrar; el valor guardado no cambia. */
    public static String pesos(BigDecimal valor) {
        if (valor == null) {
            return "";
        }
        return "$ " + PESOS.format(valor.setScale(0, RoundingMode.HALF_UP));
    }

    public static String fecha(LocalDate fecha) {
        return fecha == null ? "" : fecha.format(FECHA);
    }

    public static String hora(LocalTime hora) {
        return hora == null ? "" : hora.format(HORA);
    }

    /** "15" → "15 %". */
    public static String porcentaje(BigDecimal p) {
        return p == null ? "" : p.stripTrailingZeros().toPlainString() + " %";
    }
}
