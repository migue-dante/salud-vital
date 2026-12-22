package modelo;

import java.math.BigDecimal;

/** Porcentaje de descuento de un convenio para un tipo de consulta (relación CONVENIO–TIPO_CONSULTA). */
public class DescuentoConvenio {
    private final int idTipoConsulta;
    private final String tipoConsulta;
    private final BigDecimal porcentaje;

    public DescuentoConvenio(int idTipoConsulta, String tipoConsulta, BigDecimal porcentaje) {
        this.idTipoConsulta = idTipoConsulta;
        this.tipoConsulta = tipoConsulta;
        this.porcentaje = porcentaje;
    }

    public int getIdTipoConsulta() {
        return idTipoConsulta;
    }

    public String getTipoConsulta() {
        return tipoConsulta;
    }

    public BigDecimal getPorcentaje() {
        return porcentaje;
    }
}
