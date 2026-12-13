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
 * Acceso a factura (y a la cita que se finaliza al facturar). El SQL lo entrega Kevin.
 * Los métodos que reciben un Connection son pasos de la transacción de FacturaService.generarFactura.
 */
public class FacturaDAO {

    // Ficha -> ID: SQL_FACTURA_DATOS_COBRO | Parámetros: 1) id de la atención (int)
    //          Devuelve: hora_fin (null si no ha terminado), facturas (cuántas tiene ya),
    //                    costo_base (del tipo de consulta), porcentaje_descuento (0 si no hay convenio vigente),
    //                    total_cargos (suma de cantidad * precio de los servicios adicionales, 0 si no hay),
    //                    id_cita (null si la atención vino de un turno)
    private static final String SQL_FACTURA_DATOS_COBRO = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_FACTURA_INSERTAR | Parámetros: 1) id de la atención (int) 2) total (BigDecimal)
    //          3) estado_pago ('pagada' o 'pendiente') 4) método de pago (String o null si queda pendiente)
    //          5) fecha de pago (LocalDate o null si queda pendiente)
    //          Hace: crea la factura con la fecha de hoy. El id_factura generado lo pide Java.
    private static final String SQL_FACTURA_INSERTAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_CITA_FINALIZAR | Parámetros: 1) id de la cita (int)
    //          Hace: pasa la cita de 'en curso' a 'finalizada'.
    private static final String SQL_CITA_FINALIZAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_FACTURA_PENDIENTES | Parámetros: 1) id del paciente (int)
    //          Devuelve: id_factura, num_factura, fecha, total (solo las de estado 'pendiente')
    private static final String SQL_FACTURA_PENDIENTES = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_FACTURA_PAGAR | Parámetros: 1) método de pago (String) 2) id de la factura (int)
    //          Hace: pasa a 'pagada' con la fecha de hoy, solo si está 'pendiente'.
    //          Devuelve: filas afectadas (1 si se pagó, 0 si ya estaba pagada: HU-12 caso 3)
    private static final String SQL_FACTURA_PAGAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    /** Paso 1 de la transacción: lee lo necesario para validar y calcular el total. */
    public DatosCobro datosCobro(Connection con, int idAtencion) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_FACTURA_DATOS_COBRO)) {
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

    /** Paso 2 de la transacción: crea la factura. Devuelve su id. */
    public int insertar(Connection con, int idAtencion, BigDecimal total, boolean pagada, String metodoPago)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_FACTURA_INSERTAR, new String[]{"id_factura"})) {
            ps.setInt(1, idAtencion);
            ps.setBigDecimal(2, total);
            ps.setString(3, pagada ? "pagada" : "pendiente");
            if (pagada) {
                ps.setString(4, metodoPago);
                ps.setObject(5, LocalDate.now());
            } else {
                ps.setNull(4, Types.VARCHAR);           // una deuda todavía no tiene método ni fecha de pago
                ps.setNull(5, Types.DATE);
            }
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    /** Paso 3 de la transacción: la cita de esa atención queda finalizada. */
    public void finalizarCita(Connection con, int idCita) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_CITA_FINALIZAR)) {
            ps.setInt(1, idCita);
            ps.executeUpdate();
        }
    }

    public List<FacturaPendiente> pendientes(int idPaciente) throws SQLException {
        List<FacturaPendiente> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FACTURA_PENDIENTES)) {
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

    /** Devuelve las filas afectadas: 0 quiere decir que la factura ya estaba pagada. */
    public int pagar(int idFactura, String metodoPago) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_FACTURA_PAGAR)) {
            ps.setString(1, metodoPago);
            ps.setInt(2, idFactura);
            return ps.executeUpdate();
        }
    }
}
