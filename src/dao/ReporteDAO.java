package dao;

import config.ConexionBD;
import modelo.TablaReporte;
import modelo.TipoReporte;
import util.Formato;

import java.math.BigDecimal;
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
 * salen de los alias de cada consulta (bd/03_consultas.sql, sección 4), así que la pantalla muestra lo que la
 * consulta devuelva. Marcas en el alias: "Ingresos ($)" se muestra como pesos y "Ocupación (%)" como
 * porcentaje; la marca se quita del título.
 */
public class ReporteDAO {

    // Ficha -> ID: SQL_REP_SERVICIOS | Parámetros: 1) id de la especialidad (int, o null = todas)
    private static final String SQL_REP_SERVICIOS = """
            WITH filtro AS (
                SELECT CAST(? AS INTEGER) AS id_especialidad
            )
            SELECT r.tipo AS "Tipo",
                   r.nombre AS "Nombre",
                   r.detalle AS "Detalle",
                   r.precio AS "Precio ($)"
            FROM (
                SELECT 1 AS orden,
                       'Especialidad' AS tipo,
                       e.nombre,
                       COALESCE((SELECT STRING_AGG(vm.medico, ', ' ORDER BY vm.medico)
                                 FROM v_medicos_especialidad vm
                                 WHERE vm.id_especialidad = e.id_especialidad
                                   AND vm.activo), 'Sin médicos activos') AS detalle,
                       CAST(NULL AS NUMERIC) AS precio
                FROM especialidad e
                CROSS JOIN filtro f
                WHERE e.activo
                  AND (f.id_especialidad IS NULL OR e.id_especialidad = f.id_especialidad)
                UNION ALL
                SELECT 2, 'Tipo de consulta', tc.nombre, 'Tarifa de la consulta', tc.costo_base
                FROM tipo_consulta tc
                WHERE tc.activo
                UNION ALL
                SELECT 3, 'Servicio adicional', s.nombre, COALESCE(s.categoria, ''), s.precio_vigente
                FROM servicio_adicional s
                WHERE s.activo
            ) r
            ORDER BY r.orden, r.nombre
            """;

    // Ficha -> ID: SQL_REP_CITAS_PACIENTE | Parámetros: 1) documento (String) 2) desde (LocalDate) 3) hasta (LocalDate)
    private static final String SQL_REP_CITAS_PACIENTE = """
            SELECT vc.fecha AS "Fecha",
                   vc.hora_programada AS "Hora",
                   vc.medico AS "Médico",
                   vc.tipo_consulta AS "Tipo de consulta",
                   vc.estado AS "Estado"
            FROM v_citas_detalle vc
            WHERE vc.documento_paciente = ?
              AND vc.fecha BETWEEN ? AND ?
            ORDER BY vc.fecha DESC, vc.hora_programada DESC
            """;

    // Ficha -> ID: SQL_REP_INGRESOS | Parámetros: 1) año (int) 2) mes (int, 1 a 12)
    private static final String SQL_REP_INGRESOS = """
            WITH periodo AS (
                SELECT MAKE_DATE(CAST(? AS INTEGER), CAST(? AS INTEGER), 1) AS inicio
            ),
            detalle AS (
                SELECT s.nombre AS servicio,
                       SUM(cg.cantidad) AS cantidad,
                       SUM(cg.cantidad * cg.precio_aplicado) AS ingresos,
                       SUM(CASE WHEN f.estado_pago = 'pendiente' THEN cg.cantidad * cg.precio_aplicado ELSE 0 END) AS por_cobrar
                FROM cargo cg
                JOIN servicio_adicional s ON s.id_servicio = cg.id_servicio
                JOIN factura f ON f.id_atencion = cg.id_atencion
                CROSS JOIN periodo p
                WHERE cg.fecha_hora >= p.inicio
                  AND cg.fecha_hora < p.inicio + INTERVAL '1 month'
                GROUP BY s.nombre
            )
            SELECT r.servicio AS "Servicio",
                   r.cantidad AS "Cantidad",
                   r.ingresos AS "Ingresos ($)",
                   r.por_cobrar AS "Por cobrar ($)"
            FROM (
                SELECT 0 AS orden, servicio, cantidad, ingresos, por_cobrar
                FROM detalle
                UNION ALL
                SELECT 1, 'Total', SUM(cantidad), SUM(ingresos), SUM(por_cobrar)
                FROM detalle
                HAVING COUNT(*) > 0
            ) r
            ORDER BY r.orden, r.ingresos DESC
            """;

    // Ficha -> ID: SQL_REP_OCUPACION | Parámetros: 1) desde 2) hasta 3) id de la especialidad (o null = todas)
    private static final String SQL_REP_OCUPACION = """
            WITH filtro AS (
                SELECT CAST(? AS DATE) AS desde,
                       CAST(? AS DATE) AS hasta,
                       CAST(? AS INTEGER) AS id_especialidad
            ),
            medicos AS (
                SELECT DISTINCT vm.id_medico, vm.medico
                FROM v_medicos_especialidad vm
                CROSS JOIN filtro f
                WHERE vm.activo
                  AND (f.id_especialidad IS NULL OR vm.id_especialidad = f.id_especialidad)
            ),
            horas_horario AS (
                SELECT h.id_medico,
                       SUM(EXTRACT(EPOCH FROM (h.hora_fin - h.hora_inicio)) / 3600) AS horas
                FROM filtro f
                CROSS JOIN generate_series(f.desde, f.hasta, INTERVAL '1 day') AS d(dia)
                JOIN horario_medico h ON h.dia_semana = EXTRACT(ISODOW FROM d.dia)
                GROUP BY h.id_medico
            ),
            horas_atendidas AS (
                SELECT va.id_medico,
                       SUM(EXTRACT(EPOCH FROM (va.hora_fin - va.hora_inicio)) / 3600) AS horas
                FROM v_atencion_detalle va
                CROSS JOIN filtro f
                WHERE va.hora_fin IS NOT NULL
                  AND va.fecha BETWEEN f.desde AND f.hasta
                GROUP BY va.id_medico
            )
            SELECT m.medico AS "Médico",
                   (SELECT STRING_AGG(vm.especialidad, ', ' ORDER BY vm.especialidad)
                    FROM v_medicos_especialidad vm
                    WHERE vm.id_medico = m.id_medico) AS "Especialidades",
                   ROUND(COALESCE(hh.horas, 0), 1) AS "Horas de horario",
                   ROUND(COALESCE(ha.horas, 0), 1) AS "Horas atendidas",
                   ROUND(100 * COALESCE(ha.horas, 0) / NULLIF(hh.horas, 0), 1) AS "Ocupación (%)"
            FROM medicos m
            LEFT JOIN horas_horario hh ON hh.id_medico = m.id_medico
            LEFT JOIN horas_atendidas ha ON ha.id_medico = m.id_medico
            ORDER BY "Ocupación (%)" DESC NULLS LAST, m.medico
            """;

    // Ficha -> ID: SQL_REP_MAS_SOLICITADOS | Parámetros: 1) desde 2) hasta 3) cuántos mostrar (int)
    private static final String SQL_REP_MAS_SOLICITADOS = """
            WITH filtro AS (
                SELECT CAST(? AS DATE) AS desde,
                       CAST(? AS DATE) AS hasta
            ),
            solicitudes AS (
                SELECT tc.nombre AS servicio,
                       'Consulta' AS tipo,
                       COUNT(*) AS cantidad
                FROM v_atencion_detalle va
                JOIN tipo_consulta tc ON tc.id_tipo_consulta = va.id_tipo_consulta
                CROSS JOIN filtro f
                WHERE va.fecha BETWEEN f.desde AND f.hasta
                GROUP BY tc.nombre
                UNION ALL
                SELECT s.nombre,
                       'Servicio adicional',
                       SUM(cg.cantidad)
                FROM cargo cg
                JOIN servicio_adicional s ON s.id_servicio = cg.id_servicio
                CROSS JOIN filtro f
                WHERE CAST(cg.fecha_hora AS DATE) BETWEEN f.desde AND f.hasta
                GROUP BY s.nombre
            )
            SELECT RANK() OVER (ORDER BY cantidad DESC) AS "Puesto",
                   servicio AS "Servicio",
                   tipo AS "Tipo",
                   cantidad AS "Solicitudes"
            FROM solicitudes
            ORDER BY cantidad DESC, servicio
            LIMIT ?
            """;

    // Ficha -> ID: SQL_REP_CANCELACION | Parámetros: 1) desde 2) hasta 3) id de la especialidad (o null = todas)
    private static final String SQL_REP_CANCELACION = """
            WITH filtro AS (
                SELECT CAST(? AS DATE) AS desde,
                       CAST(? AS DATE) AS hasta,
                       CAST(? AS INTEGER) AS id_especialidad
            ),
            por_medico AS (
                SELECT CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS grupo,
                       COUNT(*) AS citas,
                       SUM(CASE WHEN c.estado = 'cancelada' THEN 1 ELSE 0 END) AS canceladas,
                       SUM(CASE WHEN c.estado = 'no asistio' THEN 1 ELSE 0 END) AS no_asistio
                FROM cita c
                JOIN persona p ON p.id_persona = c.id_medico
                CROSS JOIN filtro f
                WHERE c.fecha BETWEEN f.desde AND f.hasta
                  AND (f.id_especialidad IS NULL
                       OR EXISTS (SELECT 1
                                  FROM medico_especialidad me
                                  WHERE me.id_medico = c.id_medico
                                    AND me.id_especialidad = f.id_especialidad))
                GROUP BY c.id_medico, p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido
            )
            SELECT r.grupo AS "Médico",
                   r.citas AS "Citas",
                   r.canceladas AS "Canceladas",
                   r.no_asistio AS "No asistió",
                   ROUND(100.0 * r.canceladas / r.citas, 1) AS "Cancelación (%)",
                   ROUND(100.0 * r.no_asistio / r.citas, 1) AS "No asistencia (%)"
            FROM (
                SELECT 0 AS orden, grupo, citas, canceladas, no_asistio
                FROM por_medico
                UNION ALL
                SELECT 1, 'Total', SUM(citas), SUM(canceladas), SUM(no_asistio)
                FROM por_medico
                HAVING COUNT(*) > 0
            ) r
            ORDER BY r.orden, r.grupo
            """;

    // Ficha -> ID: SQL_REP_DEUDAS | Parámetros: ninguno
    private static final String SQL_REP_DEUDAS = """
            SELECT r.documento AS "Documento",
                   r.paciente AS "Paciente",
                   r.codeudor AS "Codeudor",
                   r.factura AS "Factura",
                   r.fecha AS "Fecha",
                   r.dias AS "Días de mora",
                   r.valor AS "Valor ($)"
            FROM (
                SELECT 0 AS orden, documento, paciente, codeudor, num_factura AS factura,
                       fecha_emision AS fecha, dias_mora AS dias, total AS valor
                FROM v_deudas
                UNION ALL
                SELECT 1, NULL, 'Total adeudado', NULL, NULL, NULL, NULL, SUM(total)
                FROM v_deudas
                HAVING COUNT(*) > 0
            ) r
            ORDER BY r.orden, r.dias DESC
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

    private static final String MARCA_PESOS = " ($)";
    private static final String MARCA_PORCENTAJE = " (%)";

    /** Convierte cualquier ResultSet en columnas + filas para la JTable. */
    private TablaReporte aTabla(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int n = meta.getColumnCount();
        List<String> columnas = new ArrayList<>();
        String[] formatos = new String[n];               // "$", "%" o null, según la marca del alias
        for (int c = 1; c <= n; c++) {
            String titulo = meta.getColumnLabel(c);      // el alias de la consulta, por ejemplo "Ingresos ($)"
            if (titulo.endsWith(MARCA_PESOS)) {
                formatos[c - 1] = "$";
                titulo = titulo.substring(0, titulo.length() - MARCA_PESOS.length());
            } else if (titulo.endsWith(MARCA_PORCENTAJE)) {
                formatos[c - 1] = "%";
                titulo = titulo.substring(0, titulo.length() - MARCA_PORCENTAJE.length());
            }
            columnas.add(titulo);
        }
        List<Object[]> filas = new ArrayList<>();
        while (rs.next()) {
            Object[] fila = new Object[n];
            for (int c = 1; c <= n; c++) {
                fila[c - 1] = mostrar(rs.getObject(c), formatos[c - 1]);
            }
            filas.add(fila);
        }
        return new TablaReporte(columnas, filas);
    }

    /** Cómo se ve cada valor en la tabla: fechas, horas, pesos y decimales con el formato del resto de la app. */
    private static Object mostrar(Object valor, String formato) {
        if (valor == null) {
            return "";
        }
        if (valor instanceof java.sql.Date) {
            return Formato.fecha(((java.sql.Date) valor).toLocalDate());     // 15/12/2026
        }
        if (valor instanceof java.sql.Time) {
            return Formato.hora(((java.sql.Time) valor).toLocalTime());      // 08:30
        }
        if (valor instanceof BigDecimal) {
            BigDecimal numero = (BigDecimal) valor;
            if ("$".equals(formato)) {
                return Formato.pesos(numero);                                  // $ 1.330.000
            }
            String texto = numero.stripTrailingZeros().toPlainString().replace('.', ',');   // 62,5
            return "%".equals(formato) ? texto + " %" : texto;
        }
        return valor;                                                          // textos y enteros, tal cual
    }
}
