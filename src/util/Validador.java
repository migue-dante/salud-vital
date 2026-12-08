package util;

import java.math.BigDecimal;

/** Validaciones de formulario que se hacen antes de llamar a un servicio. */
public final class Validador {
    private Validador() { }

    public static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    public static boolean soloDigitos(String s, int min, int max) {
        return s != null && s.length() >= min && s.length() <= max
                && s.chars().allMatch(Character::isDigit);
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
}
