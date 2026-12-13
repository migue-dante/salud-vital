package modelo;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.Locale;

/** Una franja del horario semanal de un médico (entidad débil HORARIO_MEDICO). */
public record HorarioMedico(DayOfWeek dia, LocalTime desde, LocalTime hasta) {

    /** DayOfWeek.MONDAY → "Lunes". */
    public static String nombreDia(DayOfWeek dia) {
        String d = dia.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es"));
        return d.substring(0, 1).toUpperCase() + d.substring(1);
    }
}
