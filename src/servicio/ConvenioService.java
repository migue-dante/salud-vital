package servicio;

import config.ConexionBD;
import dao.ConvenioDAO;
import modelo.ConvenioNuevo;
import modelo.ConvenioResumen;
import modelo.DescuentoConvenio;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Contrato 3: convenios con empresas y sus descuentos por tipo de consulta (HU-03, HU-14). */
public class ConvenioService {
    private static final boolean DATOS_DE_MENTIRA = true;      // false cuando exista la base (README, sección 4)

    private final ConvenioDAO convenioDAO = new ConvenioDAO();

    public List<ConvenioResumen> listar() throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return convenioDAO.listar();
        }
        return List.of(                                        // DATOS DE MENTIRA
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
        return listar().stream().filter(c -> c.activo() && c.estado(hoy).equals("vigente")).toList();
    }

    public List<DescuentoConvenio> descuentos(int idConvenio) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return convenioDAO.descuentos(idConvenio);
        }
        return switch (idConvenio) {                           // DATOS DE MENTIRA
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

    /** Porcentaje de descuento vigente hoy para el paciente en ese tipo de consulta (0 si no tiene). */
    public BigDecimal descuentoDelPaciente(int idPaciente, int idTipoConsulta) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return convenioDAO.descuentoDelPaciente(idPaciente, idTipoConsulta, LocalDate.now());
        }
        // DATOS DE MENTIRA: el paciente 2 (Carlos Andrés Pérez) tiene el Plan Empresarial Ejemplo, 15 %.
        return idPaciente == 2 && idTipoConsulta <= 2 ? new BigDecimal("15") : BigDecimal.ZERO;
    }

    /** Guarda el convenio y sus descuentos en una sola transacción (convenio + descuentos). */
    public int guardar(ConvenioNuevo c, List<DescuentoConvenio> descuentos) throws SQLException {
        if (c.fechaFin().isBefore(c.fechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }
        for (DescuentoConvenio d : descuentos) {
            if (d.porcentaje().signum() < 0 || d.porcentaje().compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("El descuento de " + d.tipoConsulta() + " debe estar entre 0 % y 100 %.");
            }
        }
        if (DATOS_DE_MENTIRA) {
            return c.idConvenio() == 0 ? 4 : c.idConvenio();
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN
            try {
                int id = c.idConvenio();
                if (id == 0) {
                    id = convenioDAO.insertar(con, c);
                } else {
                    convenioDAO.actualizar(con, c);
                }
                convenioDAO.reemplazarDescuentos(con, id, descuentos);
                con.commit();                                  // COMMIT: el convenio y sus descuentos juntos
                return id;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // ROLLBACK: no queda un convenio sin descuentos
                throw e;
            }
        }
    }
}
