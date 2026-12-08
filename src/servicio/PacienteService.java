package servicio;

import dao.PacienteDAO;
import modelo.PacienteNuevo;
import modelo.PacienteResumen;

import java.sql.SQLException;
import java.util.List;

/** Contrato 3: pacientes (HU-05). */
public class PacienteService {
    /** true mientras Kevin no entregue SQL_PACIENTE_BUSCAR. */
    private static final boolean DATOS_DE_MENTIRA = true;

    private final PacienteDAO pacienteDAO = new PacienteDAO();

    /** Busca pacientes por documento o por nombre. */
    public List<PacienteResumen> buscar(String texto) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return List.of(
                    new PacienteResumen(1, "1112223334", "Ana María Torres Ruiz", "afiliado"),
                    new PacienteResumen(2, "9876543210", "Carlos Andrés Pérez Gómez", "convenio"),
                    new PacienteResumen(3, "1006543210", "Laura Sofía Mejía Díaz", "particular"));
        }
        return pacienteDAO.buscar(texto);
    }

    /** Registra persona + paciente + subtipo + teléfonos en una sola transacción. Devuelve el id. */
    public int registrar(PacienteNuevo p) throws SQLException {
        // TODO real (fase 2): transacción con setAutoCommit(false), como FacturaService (plan, sección 9.5).
        return 4;
    }
}
