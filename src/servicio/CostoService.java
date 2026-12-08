package servicio;

import modelo.Cargo;
import modelo.DetalleCosto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;

/** Contrato 3: cálculo de costos (HU-03, HU-04). El dinero siempre en BigDecimal, nunca en double. */
public class CostoService {
    private static final BigDecimal CIEN = new BigDecimal("100");

    public static BigDecimal valorDescuento(BigDecimal costo, BigDecimal porcentaje) {
        return costo.multiply(porcentaje).divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal totalServicios(List<Cargo> cargos) {
        return cargos.stream()
                .map(c -> c.precioAplicado().multiply(BigDecimal.valueOf(c.cantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static BigDecimal total(BigDecimal costo, BigDecimal porcentaje, List<Cargo> cargos) {
        return costo.subtract(valorDescuento(costo, porcentaje))
                .add(totalServicios(cargos))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Costo de la consulta para un paciente: el descuento solo aplica si su convenio está vigente hoy. */
    public DetalleCosto calcular(int idTipoConsulta, int idPaciente) throws SQLException {
        // DATOS DE MENTIRA: consulta especializada de $80.000 con convenio del 15 %.
        // Real: leer costo_base del tipo y el porcentaje del convenio vigente con los DAO de catálogos.
        BigDecimal base = new BigDecimal("80000");
        BigDecimal porcentaje = new BigDecimal("15");
        BigDecimal descuento = valorDescuento(base, porcentaje);
        return new DetalleCosto(base, porcentaje, descuento, base.subtract(descuento));
    }
}
