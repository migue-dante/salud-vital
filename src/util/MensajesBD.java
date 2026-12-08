package util;

import java.sql.SQLException;

/** Convierte errores de PostgreSQL en mensajes que entiende el usuario. */
public final class MensajesBD {
    private MensajesBD() { }

    public static String traducir(SQLException e) {
        String codigo = e.getSQLState();                       // código estándar del error
        String texto = e.getMessage() == null ? "" : e.getMessage();

        if ("23505".equals(codigo)) {                           // se repitió un valor UNIQUE o PK
            if (texto.contains("uq_persona_documento")) {
                return "Ya existe una persona registrada con ese documento.";
            }
            if (texto.contains("uq_usuario_nombre")) {
                return "Ese nombre de usuario ya está en uso.";
            }
            return "Ese dato ya existe y no se puede repetir.";
        }
        if ("23503".equals(codigo)) {                           // llave foránea
            return "No se puede: el registro relacionado no existe o todavía se está usando.";
        }
        if ("23514".equals(codigo)) {                           // CHECK
            return "Algún valor no cumple las reglas (por ejemplo, un precio negativo).";
        }
        if ("23502".equals(codigo)) {                           // NOT NULL
            return "Falta un dato obligatorio.";
        }
        if (codigo != null && codigo.startsWith("08")) {        // problemas de conexión
            return "No hay conexión con la base de datos.";
        }
        if (texto.startsWith("Falta configurar la variable")) { // lanzado por ConexionBD
            return texto + ". Revise el README.";
        }
        return "Ocurrió un error inesperado con la base de datos.";
    }
}
