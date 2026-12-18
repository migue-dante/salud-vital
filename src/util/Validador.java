package util;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Validaciones de formulario que se hacen antes de llamar a un servicio. */
public final class Validador {
    private Validador() { }

    public static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    public static boolean soloDigitos(String s, int min, int max) {
        if (s == null || s.length() < min || s.length() > max) {
            return false;
        }
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static boolean correoValido(String s) {
        if (s == null) {
            return false;
        }
        int arroba = s.indexOf('@');
        return arroba > 0 && s.indexOf('.', arroba) > arroba + 1 && !s.endsWith(".");
    }

    /** "80.000" o "80000,50" a BigDecimal. Devuelve null si no es un número mayor o igual a 0. */
    public static BigDecimal dineroNoNegativo(String s) {
        if (vacio(s)) {
            return null;
        }
        try {
            BigDecimal v = new BigDecimal(s.trim().replace(".", "").replace(",", "."));
            return v.signum() >= 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** "2026-12-15" o "15/12/2026" a LocalDate. Devuelve null si no es una fecha válida. */
    public static LocalDate fecha(String s) {
        if (vacio(s)) {
            return null;
        }
        String t = s.trim();
        try {
            if (t.contains("/")) {
                return LocalDate.parse(t, DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            }
            return LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** "8:30" o "08:30" a LocalTime. Devuelve null si no es una hora válida. */
    public static LocalTime hora(String s) {
        if (vacio(s)) {
            return null;
        }
        try {
            return LocalTime.parse(s.trim(), DateTimeFormatter.ofPattern("H:mm"));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Porcentaje entre 0 y 100 (acepta "15" o "12,5"). Devuelve null si no cumple. */
    public static BigDecimal porcentaje(String s) {
        if (vacio(s)) {
            return null;
        }
        try {
            BigDecimal v = new BigDecimal(s.trim().replace(",", "."));
            return v.signum() >= 0 && v.compareTo(new BigDecimal("100")) <= 0 ? v : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
