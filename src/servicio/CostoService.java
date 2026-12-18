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
    private final ConvenioService convenios = new ConvenioService();

    public static BigDecimal valorDescuento(BigDecimal costo, BigDecimal porcentaje) {
        return costo.multiply(porcentaje).divide(CIEN, 2, RoundingMode.HALF_UP);
    }

    public static BigDecimal totalServicios(List<Cargo> cargos) {
        BigDecimal suma = BigDecimal.ZERO;
        for (Cargo c : cargos) {
            suma = suma.add(c.getPrecioAplicado().multiply(BigDecimal.valueOf(c.getCantidad())));
        }
        return suma;
    }

    public static BigDecimal total(BigDecimal costo, BigDecimal porcentaje, List<Cargo> cargos) {
        return costo.subtract(valorDescuento(costo, porcentaje))
                .add(totalServicios(cargos))
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Costo de la consulta para un paciente: el descuento solo aplica si su convenio está vigente hoy. */
    public DetalleCosto calcular(int idTipoConsulta, int idPaciente) throws SQLException {
        BigDecimal base = catalogos.costoDe(idTipoConsulta);
        // Cada servicio decide con su propio interruptor DATOS_DE_MENTIRA (CatalogoService y ConvenioService).
        BigDecimal porcentaje = convenios.descuentoDelPaciente(idPaciente, idTipoConsulta);
        BigDecimal descuento = valorDescuento(base, porcentaje);
        return new DetalleCosto(base, porcentaje, descuento, base.subtract(descuento));
    }
}
