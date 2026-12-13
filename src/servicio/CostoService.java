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

    private final CatalogoService catalogos = new CatalogoService();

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
        BigDecimal base = catalogos.costoDe(idTipoConsulta);
        // DATOS DE MENTIRA: el paciente 2 (Carlos Andrés Pérez) tiene el Plan Empresarial Ejemplo, 15 %.
        // Real: leer el porcentaje del convenio vigente del paciente para ese tipo de consulta (consulta de Kevin).
        BigDecimal porcentaje = idPaciente == 2 && idTipoConsulta <= 2 ? new BigDecimal("15") : BigDecimal.ZERO;
        BigDecimal descuento = valorDescuento(base, porcentaje);
        return new DetalleCosto(base, porcentaje, descuento, base.subtract(descuento));
    }
}
