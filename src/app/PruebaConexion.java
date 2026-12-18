package app;

import config.ConexionBD;
import config.EsquemaEsperado;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lo primero que cada integrante corre en su PC:
 *  1. comprueba que Java llega a PostgreSQL;
 *  2. compara las tablas y columnas de la base con bd/ESQUEMA.md (config.EsquemaEsperado).
 * La comparación usa los metadatos del driver (DatabaseMetaData), no consultas SQL: le pregunta a JDBC
 * qué tablas y columnas existen, como cuando pgAdmin muestra el árbol de la izquierda.
 */
public class PruebaConexion {
    private static final String ESQUEMA_BD = "public";    // donde crea las tablas el 01_ddl.sql

    public static void main(String[] args) {
        System.out.println("Conectando a " + ConexionBD.url() + " (datos tomados de " + ConexionBD.getOrigen() + ")");
        try (Connection con = ConexionBD.getConnection()) {
            if (!con.isValid(5)) {
                System.out.println("Conexión no válida");
                return;
            }
            DatabaseMetaData meta = con.getMetaData();
            System.out.println("Conexión exitosa a PostgreSQL " + meta.getDatabaseProductVersion());
            revisarEsquema(meta);
        } catch (SQLException e) {
            System.err.println("Error de conexión: " + e.getMessage());
        }
    }

    private static void revisarEsquema(DatabaseMetaData meta) throws SQLException {
        Set<String> existentes = tablasDeLaBase(meta);
        Set<String> presentes = new LinkedHashSet<>(existentes);   // copia: "existentes" se va vaciando
        System.out.println();
        if (existentes.isEmpty()) {
            System.out.println("La base no tiene tablas todavía: falta correr bd/01_ddl.sql.");
            return;
        }
        System.out.println("Comparando con bd/ESQUEMA.md (" + EsquemaEsperado.TABLAS.size() + " tablas):");
        int bien = 0;
        for (Map.Entry<String, List<String>> t : EsquemaEsperado.TABLAS.entrySet()) {
            String tabla = t.getKey();
            if (!existentes.remove(tabla)) {
                System.out.println("  FALTA LA TABLA  " + tabla);
                continue;
            }
            Set<String> reales = columnasDe(meta, tabla);
            List<String> faltan = new ArrayList<>();
            for (String c : t.getValue()) {
                if (!reales.remove(c)) {
                    faltan.add(c);
                }
            }
            if (faltan.isEmpty() && reales.isEmpty()) {
                System.out.println("  ok              " + tabla);
                bien++;
            } else {
                System.out.println("  DIFERENTE       " + tabla
                        + (faltan.isEmpty() ? "" : " · faltan " + faltan)
                        + (reales.isEmpty() ? "" : " · sobran " + reales));
            }
        }
        for (String sobra : existentes) {
            System.out.println("  SOBRA           " + sobra + " (no está en ESQUEMA.md)");
        }
        for (Map.Entry<String, String> r : EsquemaEsperado.RESTRICCIONES_CON_NOMBRE.entrySet()) {
            if (presentes.contains(r.getValue()) && !existeIndice(meta, r.getValue(), r.getKey())) {
                System.out.println("  NOMBRE          falta la restricción " + r.getKey() + " en " + r.getValue()
                        + " (la usa util/MensajesBD)");
            }
        }
        System.out.println(bien + " de " + EsquemaEsperado.TABLAS.size() + " tablas coinciden con el contrato.");
        revisarVistas(meta);
    }

    /** Las consultas de los DAO usan las vistas de bd/04_vistas.sql: si falta una, la pantalla que la usa falla. */
    private static void revisarVistas(DatabaseMetaData meta) throws SQLException {
        Set<String> vistas = new LinkedHashSet<>();
        try (ResultSet rs = meta.getTables(null, ESQUEMA_BD, "%", new String[]{"VIEW"})) {
            while (rs.next()) {
                vistas.add(rs.getString("TABLE_NAME"));
            }
        }
        int bien = 0;
        for (String v : EsquemaEsperado.VISTAS) {
            if (vistas.contains(v)) {
                bien++;
            } else {
                System.out.println("  FALTA LA VISTA  " + v + " (correr bd/04_vistas.sql)");
            }
        }
        System.out.println(bien + " de " + EsquemaEsperado.VISTAS.size() + " vistas de bd/04_vistas.sql.");
    }

    private static Set<String> tablasDeLaBase(DatabaseMetaData meta) throws SQLException {
        Set<String> tablas = new LinkedHashSet<>();
        try (ResultSet rs = meta.getTables(null, ESQUEMA_BD, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                tablas.add(rs.getString("TABLE_NAME"));
            }
        }
        return tablas;
    }

    private static Set<String> columnasDe(DatabaseMetaData meta, String tabla) throws SQLException {
        Set<String> columnas = new LinkedHashSet<>();
        try (ResultSet rs = meta.getColumns(null, ESQUEMA_BD, tabla, "%")) {
            while (rs.next()) {
                columnas.add(rs.getString("COLUMN_NAME"));
            }
        }
        return columnas;
    }

    /** Las restricciones UNIQUE crean un índice con su mismo nombre, así que basta buscar el índice. */
    private static boolean existeIndice(DatabaseMetaData meta, String tabla, String nombre) throws SQLException {
        try (ResultSet rs = meta.getIndexInfo(null, ESQUEMA_BD, tabla, true, false)) {
            while (rs.next()) {
                if (nombre.equals(rs.getString("INDEX_NAME"))) {
                    return true;
                }
            }
        }
        return false;
    }
}
