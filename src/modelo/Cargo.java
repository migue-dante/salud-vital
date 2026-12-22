package modelo;

import java.math.BigDecimal;

/** Un servicio adicional cargado a una atención. precioAplicado congela el precio del momento. */
public class Cargo {
    private final int idCargo;
    private final String servicio;
    private final int cantidad;
    private final BigDecimal precioAplicado;

    public Cargo(int idCargo, String servicio, int cantidad, BigDecimal precioAplicado) {
        this.idCargo = idCargo;
        this.servicio = servicio;
        this.cantidad = cantidad;
        this.precioAplicado = precioAplicado;
    }

    public int getIdCargo() {
        return idCargo;
    }

    public String getServicio() {
        return servicio;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioAplicado() {
        return precioAplicado;
    }
}
