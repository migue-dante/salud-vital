package config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Entrega conexiones a PostgreSQL. Los datos salen, en este orden:
 *  1. de las variables de entorno SALUD_DB_URL, SALUD_DB_USER y SALUD_DB_PASSWORD
 *     (launch.json de VS Code o "export" en la terminal; README, sección 2);
 *  2. si no están, del archivo bd.properties en la carpeta del proyecto, con esas mismas tres claves
 *     (se copia de bd.properties.ejemplo y no se sube al repositorio porque lleva la contraseña).
 */
public final class ConexionBD {
    private static final Path ARCHIVO = Path.of("bd.properties");
    private static Properties archivo;            // se lee una sola vez, la primera vez que se necesita

    private ConexionBD() { }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                requerido("SALUD_DB_URL"),       // jdbc:postgresql://localhost:5432/salud_vital
                requerido("SALUD_DB_USER"),
                requerido("SALUD_DB_PASSWORD"));
    }

    /** La URL configurada (sin la contraseña), para mostrarla en la prueba de conexión. */
    public static String url() {
        String url = valor("SALUD_DB_URL");
        return url == null ? "(sin configurar)" : url;
    }

    /** "variables de entorno" o "bd.properties", según de dónde salió la URL. */
    public static String getOrigen() {
        return vacio(System.getenv("SALUD_DB_URL")) ? ARCHIVO.toString() : "variables de entorno";
    }

    private static String requerido(String nombre) throws SQLException {
        String valor = valor(nombre);
        if (vacio(valor)) {
            throw new SQLException("Falta configurar la variable " + nombre);
        }
        return valor;
    }

    private static String valor(String nombre) {
        String deEntorno = System.getenv(nombre);
        if (!vacio(deEntorno)) {
            return deEntorno;
        }
        return leerArchivo().getProperty(nombre);
    }

    private static synchronized Properties leerArchivo() {
        if (archivo == null) {
            archivo = new Properties();
            if (Files.exists(ARCHIVO)) {
                try (InputStream in = Files.newInputStream(ARCHIVO)) {
                    archivo.load(in);
                } catch (IOException e) {
                    System.err.println("No se pudo leer " + ARCHIVO + ": " + e.getMessage());
                }
            }
        }
        return archivo;
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }
}
