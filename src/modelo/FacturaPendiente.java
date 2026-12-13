package modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Una factura en estado pendiente, es decir, una deuda del paciente (HU-12). */
public record FacturaPendiente(int idFactura, String numFactura, LocalDate fecha, BigDecimal total) { }
