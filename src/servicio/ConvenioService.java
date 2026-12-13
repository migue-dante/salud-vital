package servicio;

import modelo.ConvenioNuevo;
import modelo.ConvenioResumen;
import modelo.DescuentoConvenio;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Contrato 3: convenios con empresas y sus descuentos por tipo de consulta (HU-03, HU-14). */
public class ConvenioService {

    public List<ConvenioResumen> listar() throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por ConvenioDAO.
        return List.of(
                new ConvenioResumen(1, 1, "Plan Empresarial Ejemplo", "Empresa Ejemplo S.A.S.",
                        "Descuento en consultas para empleados y sus hijos menores de 18 años.",
                        LocalDate.of(2026, 1, 1), LocalDate.of(2027, 6, 30), true),
                new ConvenioResumen(2, 2, "Convenio Transportes", "Transportes Ejemplo Ltda.",
                        "Descuento en todas las consultas para conductores.",
                        LocalDate.of(2025, 2, 1), LocalDate.of(2026, 10, 31), true),
                new ConvenioResumen(3, 3, "Plan Docentes 2027", "Colegio Ejemplo",
                        "Descuento en consulta odontológica.",
                        LocalDate.of(2027, 1, 1), LocalDate.of(2027, 12, 31), true));
    }

    /** Solo los vigentes hoy: son los que se pueden asignar a un paciente nuevo. */
    public List<ConvenioResumen> listarVigentes() throws SQLException {
        LocalDate hoy = LocalDate.now();
        return listar().stream().filter(c -> c.estado(hoy).equals("vigente")).toList();
    }

    public List<DescuentoConvenio> descuentos(int idConvenio) throws SQLException {
        // DATOS DE MENTIRA
        return switch (idConvenio) {
            case 1 -> List.of(new DescuentoConvenio(1, "Consulta general", new BigDecimal("15")),
                    new DescuentoConvenio(2, "Consulta especializada", new BigDecimal("15")));
            case 2 -> List.of(new DescuentoConvenio(1, "Consulta general", new BigDecimal("10")),
                    new DescuentoConvenio(2, "Consulta especializada", new BigDecimal("10")),
                    new DescuentoConvenio(3, "Consulta odontológica", new BigDecimal("10")),
                    new DescuentoConvenio(4, "Urgencias", new BigDecimal("10")));
            case 3 -> List.of(new DescuentoConvenio(3, "Consulta odontológica", new BigDecimal("20")));
            default -> List.of();
        };
    }

    /** Guarda el convenio y sus descuentos. Real: una sola transacción (convenio + descuentos). */
    public int guardar(ConvenioNuevo c, List<DescuentoConvenio> descuentos) throws SQLException {
        if (c.fechaFin().isBefore(c.fechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }
        for (DescuentoConvenio d : descuentos) {
            if (d.porcentaje().signum() < 0 || d.porcentaje().compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("El descuento de " + d.tipoConsulta() + " debe estar entre 0 % y 100 %.");
            }
        }
        // TODO real: una transacción (setAutoCommit(false)) que guarda el convenio y reemplaza sus descuentos, y commit.
        return c.idConvenio() == 0 ? 4 : c.idConvenio();
    }
}
