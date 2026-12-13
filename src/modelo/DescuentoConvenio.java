package modelo;

import java.math.BigDecimal;

/** Porcentaje de descuento de un convenio para un tipo de consulta (relación CONVENIO–TIPO_CONSULTA). */
public record DescuentoConvenio(int idTipoConsulta, String tipoConsulta, BigDecimal porcentaje) { }
