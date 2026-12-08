package modelo;

import java.math.BigDecimal;

/** Un servicio adicional cargado a una atención. precioAplicado congela el precio del momento. */
public record Cargo(int idCargo, String servicio, int cantidad, BigDecimal precioAplicado) { }
