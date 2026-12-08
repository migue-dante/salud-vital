package servicio;

import modelo.TablaReporte;
import modelo.TipoReporte;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/** Contrato 3: reportes de dirección (HU-18 a HU-24). Los filtros van por nombre (desde, hasta, documento...). */
public class ReporteService {

    public TablaReporte ejecutar(TipoReporte tipo, Map<String, Object> filtros) throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por ReporteDAO, que consulta las vistas de Kevin.
        if (tipo == TipoReporte.DEUDAS_PENDIENTES) {
            return new TablaReporte(
                    List.of("Documento", "Paciente", "Factura", "Fecha", "Valor"),
                    List.<Object[]>of(new Object[]{"9876543210", "Carlos Andrés Pérez Gómez", "F-0007", "2026-11-28", "45000.00"}));
        }
        return new TablaReporte(List.of("Mensaje"),
                List.<Object[]>of(new Object[]{"Reporte pendiente: " + tipo}));
    }
}
