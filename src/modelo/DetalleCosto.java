package modelo;

import java.math.BigDecimal;

/** Costo de una consulta: valor base, descuento del convenio y total. */
public class DetalleCosto {
    private final BigDecimal costoBase;
    private final BigDecimal porcentajeDescuento;
    private final BigDecimal valorDescuento;
    private final BigDecimal total;

    public DetalleCosto(BigDecimal costoBase, BigDecimal porcentajeDescuento, BigDecimal valorDescuento, BigDecimal total) {
        this.costoBase = costoBase;
        this.porcentajeDescuento = porcentajeDescuento;
        this.valorDescuento = valorDescuento;
        this.total = total;
    }

    public BigDecimal getCostoBase() {
        return costoBase;
    }

    public BigDecimal getPorcentajeDescuento() {
        return porcentajeDescuento;
    }

    public BigDecimal getValorDescuento() {
        return valorDescuento;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
