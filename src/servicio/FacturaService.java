package servicio;

import modelo.FacturaPendiente;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/**
 * Contrato 3: factura, deuda y pago (HU-11, HU-12).
 * Versión real (fase 3): la transacción de la sección 9.5 del plan maestro
 * (factura + finalizar la cita o el turno, con commit o rollback).
 */
public class FacturaService {

    /** Genera la factura de una atención terminada. pagaAhora = false la deja pendiente (deuda). */
    public int generarFactura(int idAtencion, boolean pagaAhora, String metodoPago) throws SQLException {
        return 1;                                // DATOS DE MENTIRA
    }

    /** Facturas pendientes (deudas) de un paciente. */
    public List<FacturaPendiente> pendientes(int idPaciente) throws SQLException {
        return switch (idPaciente) {             // DATOS DE MENTIRA
            case 1 -> List.of(new FacturaPendiente(5, "F-0005", LocalDate.of(2026, 11, 12), new BigDecimal("36000")));
            case 2 -> List.of(new FacturaPendiente(7, "F-0007", LocalDate.of(2026, 11, 28), new BigDecimal("45000")));
            default -> List.of();
        };
    }

    /** Pasa una factura pendiente a pagada con la fecha de hoy (HU-12). Real: solo si sigue pendiente. */
    public void registrarPago(int idFactura, String metodoPago) throws SQLException {
    }
}
