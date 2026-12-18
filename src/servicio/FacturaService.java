package servicio;

import config.ConexionBD;
import config.ModoDatos;
import dao.FacturaDAO;
import modelo.DatosCobro;
import modelo.FacturaPendiente;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrato 3: factura, deuda y pago (HU-11, HU-12).
 * Versión real (fase 3): la transacción de la sección 9.5 del plan maestro
 * (factura + finalizar la cita o el turno, con commit o rollback).
 */
public class FacturaService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

    private final FacturaDAO facturaDAO = new FacturaDAO();

    /**
     * Genera la factura de una atención terminada. pagaAhora = false la deja pendiente (deuda).
     * Es una transacción de 4 pasos: leer y validar, sacar el número, crear la factura, finalizar la cita.
     * La factura guarda el costo y el descuento del momento; el total es derivado (bd/ESQUEMA.md, tabla factura).
     */
    public int generarFactura(int idAtencion, boolean pagaAhora, String metodoPago) throws SQLException {
        if (pagaAhora && (metodoPago == null || metodoPago.isBlank())) {
            throw new IllegalArgumentException("Elija el método de pago.");
        }
        if (DATOS_DE_MENTIRA) {
            return 1;
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // empieza la transacción (BEGIN)
            try {
                DatosCobro d = facturaDAO.datosCobro(con, idAtencion);
                if (d.getHoraFin() == null) {                     // HU-11 caso 4
                    throw new IllegalArgumentException("Registre la hora de fin de la atención antes de facturar.");
                }
                if (d.getFacturas() > 0) {
                    throw new IllegalArgumentException("Esa atención ya tiene factura.");
                }
                String numero = facturaDAO.siguienteNumero(con);   // F-0001, F-0002…
                int idFactura = facturaDAO.insertar(con, idAtencion, numero, d.getCostoBase(),
                        d.getPorcentajeDescuento(), pagaAhora, pagaAhora ? metodoPago.toLowerCase() : null);
                if (d.getIdCita() != null) {                      // si vino de un turno no hay cita que cerrar
                    facturaDAO.finalizarCita(con, d.getIdCita());
                }
                con.commit();                                  // los 4 pasos quedan guardados juntos (COMMIT)
                return idFactura;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // si uno falla, se deshacen todos (ROLLBACK)
                throw e;
            }
        }
    }

    /** Facturas pendientes (deudas) de un paciente. */
    public List<FacturaPendiente> pendientes(int idPaciente) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return facturaDAO.pendientes(idPaciente);
        }
        switch (idPaciente) {                                  // DATOS DE MENTIRA
            case 1:
                return List.of(new FacturaPendiente(5, "F-0005", LocalDate.of(2026, 11, 12), new BigDecimal("36000")));
            case 2:
                return List.of(new FacturaPendiente(7, "F-0007", LocalDate.of(2026, 11, 28), new BigDecimal("45000")));
            default:
                return List.of();
        }
    }

    /** Pasa una factura pendiente a pagada con la fecha de hoy (HU-12). Real: solo si sigue pendiente. */
    public void registrarPago(int idFactura, String metodoPago) throws SQLException {
        if (metodoPago == null || metodoPago.isBlank()) {
            throw new IllegalArgumentException("Elija el método de pago.");
        }
        if (!DATOS_DE_MENTIRA && facturaDAO.pagar(idFactura, metodoPago.toLowerCase()) == 0) {
            throw new IllegalArgumentException("Esa factura ya estaba pagada.");   // HU-12 caso 3
        }
    }
}
