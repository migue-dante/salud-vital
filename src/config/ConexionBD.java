package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Entrega conexiones a PostgreSQL leyendo los datos de variables de entorno. */
public final class ConexionBD {
    private ConexionBD() { }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                requerido("SALUD_DB_URL"),       // jdbc:postgresql://localhost:5432/salud_vital
                requerido("SALUD_DB_USER"),
                requerido("SALUD_DB_PASSWORD"));
    }

    private static String requerido(String nombre) throws SQLException {
        String valor = System.getenv(nombre);
        if (valor == null || valor.isBlank()) {
            throw new SQLException("Falta configurar la variable " + nombre);
        }
        return valor;
    }
}
