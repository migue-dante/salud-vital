package servicio;

import config.ConexionBD;
import config.ModoDatos;
import dao.ConvenioDAO;
import modelo.ConvenioNuevo;
import modelo.ConvenioResumen;
import modelo.DescuentoConvenio;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Contrato 3: convenios con empresas y sus descuentos por tipo de consulta (HU-03, HU-14). */
public class ConvenioService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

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
        List<ConvenioResumen> vigentes = new ArrayList<>();
        for (ConvenioResumen c : listar()) {
            if (c.isActivo() && c.estado(hoy).equals("vigente")) {
                vigentes.add(c);
            }
        }
        return vigentes;
    }

    public List<DescuentoConvenio> descuentos(int idConvenio) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return convenioDAO.descuentos(idConvenio);
        }
        switch (idConvenio) {                                  // DATOS DE MENTIRA
            case 1:
                return List.of(new DescuentoConvenio(1, "Consulta general", new BigDecimal("15")),
                        new DescuentoConvenio(2, "Consulta especializada", new BigDecimal("15")));
            case 2:
                return List.of(new DescuentoConvenio(1, "Consulta general", new BigDecimal("10")),
                        new DescuentoConvenio(2, "Consulta especializada", new BigDecimal("10")),
                        new DescuentoConvenio(3, "Consulta odontológica", new BigDecimal("10")),
                        new DescuentoConvenio(4, "Urgencias", new BigDecimal("10")));
            case 3:
                return List.of(new DescuentoConvenio(3, "Consulta odontológica", new BigDecimal("20")));
            default:
                return List.of();
        }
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
        if (c.getFechaFin().isBefore(c.getFechaInicio())) {
            throw new IllegalArgumentException("La fecha de fin no puede ser anterior a la de inicio.");
        }
        for (DescuentoConvenio d : descuentos) {
            if (d.getPorcentaje().signum() < 0 || d.getPorcentaje().compareTo(new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException("El descuento de " + d.getTipoConsulta() + " debe estar entre 0 % y 100 %.");
            }
        }
        if (DATOS_DE_MENTIRA) {
            return c.getIdConvenio() == 0 ? 4 : c.getIdConvenio();
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN
            try {
                int id = c.getIdConvenio();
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
