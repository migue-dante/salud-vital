package dao;

import config.ConexionBD;
import modelo.TablaReporte;
import modelo.TipoReporte;
import util.Formato;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Reportes de dirección (HU-18 a HU-24). Un solo método sirve para los 7: los títulos de las columnas
 * salen de los alias que ponga Kevin en cada consulta, así que la pantalla muestra lo que la consulta devuelva.
 */
public class ReporteDAO {

    // Ficha -> ID: SQL_REP_SERVICIOS | Parámetros: 1) id de la especialidad (int, o null = todas)
    private static final String SQL_REP_SERVICIOS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_REP_CITAS_PACIENTE | Parámetros: 1) documento (String) 2) desde (LocalDate) 3) hasta (LocalDate)
    private static final String SQL_REP_CITAS_PACIENTE = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_REP_INGRESOS | Parámetros: 1) año (int) 2) mes (int, 1 a 12)
    private static final String SQL_REP_INGRESOS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_REP_OCUPACION | Parámetros: 1) desde 2) hasta 3) id de la especialidad (o null = todas)
    private static final String SQL_REP_OCUPACION = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_REP_MAS_SOLICITADOS | Parámetros: 1) desde 2) hasta 3) cuántos mostrar (int)
    private static final String SQL_REP_MAS_SOLICITADOS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_REP_CANCELACION | Parámetros: 1) desde 2) hasta 3) id de la especialidad (o null = todas)
    private static final String SQL_REP_CANCELACION = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_REP_DEUDAS | Parámetros: ninguno
    private static final String SQL_REP_DEUDAS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    /** Corre la consulta del reporte con sus parámetros en el orden de la ficha. */
    public TablaReporte consultar(TipoReporte tipo, Object... parametros) throws SQLException {
        String sql;
        switch (tipo) {
            case SERVICIOS_DISPONIBLES:
                sql = SQL_REP_SERVICIOS;
                break;
            case CITAS_PACIENTE:
                sql = SQL_REP_CITAS_PACIENTE;
                break;
            case INGRESOS_MENSUALES:
                sql = SQL_REP_INGRESOS;
                break;
            case OCUPACION_MEDICOS:
                sql = SQL_REP_OCUPACION;
                break;
            case SERVICIOS_MAS_SOLICITADOS:
                sql = SQL_REP_MAS_SOLICITADOS;
                break;
            case TASA_CANCELACION:
                sql = SQL_REP_CANCELACION;
                break;
            case DEUDAS_PENDIENTES:
                sql = SQL_REP_DEUDAS;
                break;
            default:
                throw new IllegalArgumentException("Reporte desconocido: " + tipo);
        }
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, sql)) {
            for (int i = 0; i < parametros.length; i++) {
                if (parametros[i] == null) {
                    ps.setNull(i + 1, Types.INTEGER);   // solo la especialidad puede ir vacía ("Todas")
                } else {
                    ps.setObject(i + 1, parametros[i]); // String, Integer y LocalDate entran directo
                }
            }
            try (ResultSet rs = ps.executeQuery()) {
                return aTabla(rs);
            }
        }
    }

    /** Convierte cualquier ResultSet en columnas + filas para la JTable. */
    private TablaReporte aTabla(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int n = meta.getColumnCount();
        List<String> columnas = new ArrayList<>();
        for (int c = 1; c <= n; c++) {
            columnas.add(meta.getColumnLabel(c));        // el alias de la consulta, por ejemplo "Tasa de cancelación"
        }
        List<Object[]> filas = new ArrayList<>();
        while (rs.next()) {
            Object[] fila = new Object[n];
            for (int c = 1; c <= n; c++) {
                Object valor = rs.getObject(c);
                if (valor instanceof java.sql.Date d) {
                    valor = Formato.fecha(d.toLocalDate());     // 15/12/2026, igual que el resto de la app
                } else if (valor instanceof java.sql.Time t) {
                    valor = Formato.hora(t.toLocalTime());      // 08:30
                }
                fila[c - 1] = valor;
            }
            filas.add(fila);
        }
        return new TablaReporte(columnas, filas);
    }
}
