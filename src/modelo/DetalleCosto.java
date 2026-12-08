package modelo;

import java.math.BigDecimal;

/** Costo de una consulta: valor base, descuento del convenio y total. */
public record DetalleCosto(BigDecimal costoBase, BigDecimal porcentajeDescuento,
                           BigDecimal valorDescuento, BigDecimal total) { }
