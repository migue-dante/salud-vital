package modelo;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Lo que se necesita para facturar una atención (HU-11). idCita es null si la atención vino de un turno.
 * facturas cuenta las facturas que ya tiene la atención (debe ser 0 para facturar).
 */
public record DatosCobro(LocalTime horaFin, int facturas, BigDecimal costoBase,
                         BigDecimal porcentajeDescuento, BigDecimal totalCargos, Integer idCita) { }
