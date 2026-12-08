package app;

import config.ConexionBD;

import java.sql.Connection;

/** Lo primero que cada integrante corre en su PC: comprueba que Java llega a PostgreSQL. */
public class PruebaConexion {
    public static void main(String[] args) {
        try (Connection con = ConexionBD.getConnection()) {
            System.out.println(con.isValid(5) ? "Conexión exitosa a PostgreSQL" : "Conexión no válida");
        } catch (Exception e) {
            System.err.println("Error de conexión: " + e.getMessage());
        }
    }
}
