package modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Una factura en estado pendiente, es decir, una deuda del paciente (HU-12). */
public class FacturaPendiente {
    private final int idFactura;
    private final String numFactura;
    private final LocalDate fecha;
    private final BigDecimal total;

    public FacturaPendiente(int idFactura, String numFactura, LocalDate fecha, BigDecimal total) {
        this.idFactura = idFactura;
        this.numFactura = numFactura;
        this.fecha = fecha;
        this.total = total;
    }

    public int getIdFactura() {
        return idFactura;
    }

    public String getNumFactura() {
        return numFactura;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public BigDecimal getTotal() {
        return total;
    }
}
