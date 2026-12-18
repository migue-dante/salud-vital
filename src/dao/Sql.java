package dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Prepara las sentencias de los DAO. Antes de prepararla revisa que la constante ya tenga el SQL del equipo:
 * si todavía es el marcador "SQL DEL EQUIPO", avisa en qué método falta en vez de mandar un texto vacío a
 * PostgreSQL (que daría un error confuso o, peor, "0 filas afectadas" sin decir por qué).
 * Así se puede pasar un servicio a DATOS_DE_MENTIRA = false aunque falten consultas: solo falla lo que falta.
 */
final class Sql {
    /** Código propio (las clases de error de 5 caracteres que empiezan por "SV" no las usa PostgreSQL). */
    static final String FALTA_CONSULTA = "SV001";

    private Sql() { }

    static PreparedStatement preparar(Connection con, String sql) throws SQLException {
        revisar(sql);
        return con.prepareStatement(sql);
    }

    /** Igual, pero pide de vuelta la llave que genere la base (columnas identity). */
    static PreparedStatement preparar(Connection con, String sql, String[] llaves) throws SQLException {
        revisar(sql);
        return con.prepareStatement(sql, llaves);
    }

    private static void revisar(String sql) throws SQLException {
        if (sql == null || sql.isBlank() || sql.contains("SQL DEL EQUIPO")) {
            StackTraceElement quien = Thread.currentThread().getStackTrace()[3];   // el método del DAO
            String clase = quien.getClassName().substring(quien.getClassName().lastIndexOf('.') + 1);
            throw new SQLException("Falta pegar la consulta del equipo en " + clase + "." + quien.getMethodName()
                    + " (ver bd/CATALOGO.md)", FALTA_CONSULTA);
        }
    }
}
