package dao;

import config.ConexionBD;
import modelo.DatosCobro;
import modelo.FacturaPendiente;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a factura (y a la cita que se finaliza al facturar). El SQL está en bd/03_consultas.sql.
 * Los métodos que reciben un Connection son pasos de la transacción de FacturaService.generarFactura.
 */
public class FacturaDAO {

    // Ficha -> ID: SQL_FACTURA_DATOS_COBRO | Parámetros: 1) id de la atención (int)
    //          Devuelve: hora_fin (null si no ha terminado), facturas (cuántas tiene ya),
    //                    costo_base (del tipo de consulta), porcentaje_descuento (0 si no hay convenio vigente),
    //                    total_cargos (suma de cantidad * precio de los servicios adicionales, 0 si no hay),
    //                    id_cita (null si la atención vino de un turno)
    private static final String SQL_FACTURA_DATOS_COBRO = """
            SELECT va.hora_fin,
                   (SELECT COUNT(*)
                    FROM factura f
                    WHERE f.id_atencion = va.id_atencion) AS facturas,
                   tc.costo_base,
                   COALESCE((SELECT cd.porcentaje
                             FROM paciente_convenio pc
                             JOIN convenio co ON co.id_convenio = pc.id_convenio
                             JOIN convenio_descuento cd ON cd.id_convenio = pc.id_convenio
                             WHERE pc.id_persona = va.id_paciente
                               AND cd.id_tipo_consulta = va.id_tipo_consulta
                               AND co.activo
                               AND CURRENT_DATE BETWEEN co.fecha_inicio AND co.fecha_fin), 0) AS porcentaje_descuento,
                   (SELECT COALESCE(SUM(cg.cantidad * cg.precio_aplicado), 0)
                    FROM cargo cg
                    WHERE cg.id_atencion = va.id_atencion) AS total_cargos,
                   va.id_cita
            FROM v_atencion_detalle va
            JOIN tipo_consulta tc ON tc.id_tipo_consulta = va.id_tipo_consulta
            WHERE va.id_atencion = ?
            """;

    // Ficha -> ID: SQL_FACTURA_SIGUIENTE_NUMERO | Parámetros: ninguno
    //          Devuelve: siguiente (int): 1 + la cantidad de facturas que ya existen (1 si no hay ninguna).
    //          Java lo convierte en num_factura: F-0001, F-0002…
    private static final String SQL_FACTURA_SIGUIENTE_NUMERO = """
            SELECT COUNT(*) + 1 AS siguiente
            FROM factura
            """;

    // Ficha -> ID: SQL_FACTURA_INSERTAR | Parámetros: 1) id de la atención (int) 2) num_factura (String)
    //          3) costo_consulta (BigDecimal) 4) porcentaje_descuento (BigDecimal, 0 si no hay convenio)
    //          5) estado_pago ('pagada' o 'pendiente') 6) método de pago (String o null si queda pendiente)
    //          7) fecha de pago (LocalDate o null si queda pendiente)
    //          Hace: crea la factura con la fecha de hoy como fecha_emision. El id_factura generado lo pide Java.
    //          El total NO se guarda: es el atributo derivado [total] del MER (bd/ESQUEMA.md, tabla factura).
    private static final String SQL_FACTURA_INSERTAR = """
            INSERT INTO factura (id_atencion, num_factura, fecha_emision, costo_consulta, porcentaje_descuento,
                                 estado_pago, metodo_pago, fecha_pago)
            VALUES (?, ?, CURRENT_DATE, ?, ?, ?, ?, ?)
            """;

    // Ficha -> ID: SQL_CITA_FINALIZAR | Parámetros: 1) id de la cita (int)
    //          Hace: pasa la cita de 'en curso' a 'finalizada'.
    private static final String SQL_CITA_FINALIZAR = """
            UPDATE cita
            SET estado = 'finalizada'
            WHERE id_cita = ?
              AND estado = 'en curso'
            """;

    // Ficha -> ID: SQL_FACTURA_PENDIENTES | Parámetros: 1) id del paciente (int)
    //          Devuelve: id_factura, num_factura, fecha (la de emisión), total (calculado: consulta con
    //          descuento + cargos; puede salir de la vista v_factura_total). Solo las de estado 'pendiente'.
    private static final String SQL_FACTURA_PENDIENTES = """
            SELECT id_factura,
                   num_factura,
                   fecha_emision AS fecha,
                   total
            FROM v_factura_total
            WHERE id_paciente = ?
              AND estado_pago = 'pendiente'
            ORDER BY fecha_emision, num_factura
            """;

    // Ficha -> ID: SQL_FACTURA_PAGAR | Parámetros: 1) método de pago (String) 2) id de la factura (int)
    //          Hace: pasa a 'pagada' con la fecha de hoy, solo si está 'pendiente'.
    //          Devuelve: filas afectadas (1 si se pagó, 0 si ya estaba pagada: HU-12 caso 3)
    private static final String SQL_FACTURA_PAGAR = """
            UPDATE factura
            SET estado_pago = 'pagada',
                metodo_pago = ?,
                fecha_pago = CURRENT_DATE
            WHERE id_factura = ?
              AND estado_pago = 'pendiente'
            """;

    // Ficha -> ID: SQL_FACTURA_DEUDA_TOTAL | Parámetros: 1) id del paciente (int)
    //          Devuelve: deuda (BigDecimal): la suma de los totales de sus facturas pendientes, 0 si no tiene.
    //          La usa la alerta de deuda al agendar (HU-06 caso 3).
    private static final String SQL_FACTURA_DEUDA_TOTAL = """
            SELECT COALESCE(SUM(total), 0) AS deuda
            FROM v_factura_total
            WHERE id_paciente = ?
              AND estado_pago = 'pendiente'
            """;

    /** Paso 1 de la transacción: lee lo necesario para validar y calcular el total. */
    public DatosCobro datosCobro(Connection con, int idAtencion) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_FACTURA_DATOS_COBRO)) {
            ps.setInt(1, idAtencion);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("No existe esa atención.");
                }
                return new DatosCobro(
                        rs.getObject("hora_fin", LocalTime.class),
                        rs.getInt("facturas"),
                        rs.getBigDecimal("costo_base"),
                        rs.getBigDecimal("porcentaje_descuento"),
                        rs.getBigDecimal("total_cargos"),
                        rs.getObject("id_cita", Integer.class));
            }
        }
    }

    /** Paso 2 de la transacción: el número de la factura nueva (F-0001, F-0002…). */
    public String siguienteNumero(Connection con) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_FACTURA_SIGUIENTE_NUMERO);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("F-%04d", rs.getInt("siguiente"));
        }
    }

    /**
     * Paso 3 de la transacción: crea la factura con los valores del momento. Devuelve su id.
     * Guarda el costo y el descuento (no el total) para que un cambio de tarifa no altere las facturas viejas.
     */
    public int insertar(Connection con, int idAtencion, String numFactura, BigDecimal costoConsulta,
                        BigDecimal porcentajeDescuento, boolean pagada, String metodoPago) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_FACTURA_INSERTAR, new String[]{"id_factura"})) {
            ps.setInt(1, idAtencion);
            ps.setString(2, numFactura);
            ps.setBigDecimal(3, costoConsulta);
            ps.setBigDecimal(4, porcentajeDescuento);
            ps.setString(5, pagada ? "pagada" : "pendiente");
            if (pagada) {
                ps.setString(6, metodoPago);
                ps.setObject(7, LocalDate.now());
            } else {
                ps.setNull(6, Types.VARCHAR);           // una deuda todavía no tiene método ni fecha de pago
                ps.setNull(7, Types.DATE);
            }
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    /** Paso 4 de la transacción: la cita de esa atención queda finalizada. */
    public void finalizarCita(Connection con, int idCita) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_CITA_FINALIZAR)) {
            ps.setInt(1, idCita);
            ps.executeUpdate();
        }
    }

    public List<FacturaPendiente> pendientes(int idPaciente) throws SQLException {
        List<FacturaPendiente> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_FACTURA_PENDIENTES)) {
            ps.setInt(1, idPaciente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new FacturaPendiente(
                            rs.getInt("id_factura"),
                            rs.getString("num_factura"),
                            rs.getObject("fecha", LocalDate.class),
                            rs.getBigDecimal("total")));
                }
            }
        }
        return lista;
    }

    /** Lo que el paciente debe en facturas pendientes (0 si no debe nada). */
    public BigDecimal deudaTotal(int idPaciente) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_FACTURA_DEUDA_TOTAL)) {
            ps.setInt(1, idPaciente);
            try (ResultSet rs = ps.executeQuery()) {
                BigDecimal deuda = rs.next() ? rs.getBigDecimal("deuda") : null;
                return deuda == null ? BigDecimal.ZERO : deuda;
            }
        }
    }

    /** Devuelve las filas afectadas: 0 quiere decir que la factura ya estaba pagada. */
    public int pagar(int idFactura, String metodoPago) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_FACTURA_PAGAR)) {
            ps.setString(1, metodoPago);
            ps.setInt(2, idFactura);
            return ps.executeUpdate();
        }
    }
}
