package modelo;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Lo que se necesita para facturar una atención (HU-11). idCita es null si la atención vino de un turno.
 * facturas cuenta las facturas que ya tiene la atención (debe ser 0 para facturar).
 */
public class DatosCobro {
    private final LocalTime horaFin;
    private final int facturas;
    private final BigDecimal costoBase;
    private final BigDecimal porcentajeDescuento;
    private final BigDecimal totalCargos;
    private final Integer idCita;

    public DatosCobro(LocalTime horaFin, int facturas, BigDecimal costoBase, BigDecimal porcentajeDescuento, BigDecimal totalCargos, Integer idCita) {
        this.horaFin = horaFin;
        this.facturas = facturas;
        this.costoBase = costoBase;
        this.porcentajeDescuento = porcentajeDescuento;
        this.totalCargos = totalCargos;
        this.idCita = idCita;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public int getFacturas() {
        return facturas;
    }

    public BigDecimal getCostoBase() {
        return costoBase;
    }

    public BigDecimal getPorcentajeDescuento() {
        return porcentajeDescuento;
    }

    public BigDecimal getTotalCargos() {
        return totalCargos;
    }

    public Integer getIdCita() {
        return idCita;
    }
}
