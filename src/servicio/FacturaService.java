package servicio;

import config.ConexionBD;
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
    private static final boolean DATOS_DE_MENTIRA = true;      // false cuando exista la base (README, sección 4)

    private final FacturaDAO facturaDAO = new FacturaDAO();

    /**
     * Genera la factura de una atención terminada. pagaAhora = false la deja pendiente (deuda).
     * Es una transacción de 3 pasos: leer y validar, crear la factura, finalizar la cita.
     */
    public int generarFactura(int idAtencion, boolean pagaAhora, String metodoPago) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return 1;
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // empieza la transacción (BEGIN)
            try {
                DatosCobro d = facturaDAO.datosCobro(con, idAtencion);
                if (d.horaFin() == null) {                     // HU-11 caso 4
                    throw new IllegalArgumentException("Registre la hora de fin de la atención antes de facturar.");
                }
                if (d.facturas() > 0) {
                    throw new IllegalArgumentException("Esa atención ya tiene factura.");
                }
                BigDecimal total = d.costoBase()
                        .subtract(CostoService.valorDescuento(d.costoBase(), d.porcentajeDescuento()))
                        .add(d.totalCargos());                 // consulta con descuento + servicios adicionales
                int idFactura = facturaDAO.insertar(con, idAtencion, total, pagaAhora, metodoPago);
                if (d.idCita() != null) {                      // si vino de un turno no hay cita que cerrar
                    facturaDAO.finalizarCita(con, d.idCita());
                }
                con.commit();                                  // los 3 pasos quedan guardados juntos (COMMIT)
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
        return switch (idPaciente) {             // DATOS DE MENTIRA
            case 1 -> List.of(new FacturaPendiente(5, "F-0005", LocalDate.of(2026, 11, 12), new BigDecimal("36000")));
            case 2 -> List.of(new FacturaPendiente(7, "F-0007", LocalDate.of(2026, 11, 28), new BigDecimal("45000")));
            default -> List.of();
        };
    }

    /** Pasa una factura pendiente a pagada con la fecha de hoy (HU-12). Real: solo si sigue pendiente. */
    public void registrarPago(int idFactura, String metodoPago) throws SQLException {
        if (!DATOS_DE_MENTIRA && facturaDAO.pagar(idFactura, metodoPago) == 0) {
            throw new IllegalArgumentException("Esa factura ya estaba pagada.");   // HU-12 caso 3
        }
    }
}
