package servicio;

import modelo.ConvenioNuevo;
import modelo.ConvenioResumen;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Contrato 3: convenios con empresas y sus descuentos por tipo de consulta (HU-14). */
public class ConvenioService {

    public List<ConvenioResumen> listar() throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por ConvenioDAO.
        return List.of(
                new ConvenioResumen(1, "Convenio empleados", "Empresa Ejemplo S.A.S.",
                        LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31), true),
                new ConvenioResumen(2, "Convenio vencido", "Empresa Ejemplo S.A.S.",
                        LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31), true));
    }

    public int guardar(ConvenioNuevo c) throws SQLException {
        // TODO real: validar que fechaFin no sea anterior a fechaInicio antes de guardar.
        return 3;
    }

    public void guardarDescuento(int idConvenio, int idTipoConsulta, BigDecimal porcentaje) throws SQLException {
        // TODO real: el CHECK de la base exige porcentaje entre 0 y 100; validarlo también aquí.
    }
}
