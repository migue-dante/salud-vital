package servicio;

import java.sql.SQLException;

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

    /** Pasa una factura pendiente a pagada (HU-12). */
    public void registrarPago(int idFactura, String metodoPago) throws SQLException {
    }
}
