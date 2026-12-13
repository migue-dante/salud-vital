package servicio;

import dao.PacienteDAO;
import modelo.PacienteNuevo;
import modelo.PacienteResumen;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrato 3: pacientes (HU-05). */
public class PacienteService {
    /** true mientras Kevin no entregue SQL_PACIENTE_BUSCAR. */
    private static final boolean DATOS_DE_MENTIRA = true;

    private static final List<PacienteResumen> PRUEBA = List.of(
            new PacienteResumen(1, "1112223334", "Ana María Torres Ruiz", "afiliado"),
            new PacienteResumen(2, "94512870", "Carlos Andrés Pérez Gómez", "convenio"),
            new PacienteResumen(3, "1006543210", "Laura Sofía Mejía Díaz", "particular"),
            new PacienteResumen(4, "29876123", "María Elena Torres Cifuentes", "afiliado"),
            new PacienteResumen(5, "1144098765", "Andrés Felipe Torres Lozano", "particular"));

    private final PacienteDAO pacienteDAO = new PacienteDAO();

    /** Busca pacientes por documento o por nombre. */
    public List<PacienteResumen> buscar(String texto) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            String t = texto.toLowerCase();
            return PRUEBA.stream()
                    .filter(p -> p.documento().contains(t) || p.nombreCompleto().toLowerCase().contains(t))
                    .toList();
        }
        return pacienteDAO.buscar(texto);
    }

    /** El paciente con ese documento exacto, o vacío si no está registrado (HU-04 caso 3). */
    public Optional<PacienteResumen> buscarPorDocumento(String documento) throws SQLException {
        // Real: una consulta por num_documento (Kevin). Con datos de mentira se busca en la lista.
        return PRUEBA.stream().filter(p -> p.documento().equals(documento.trim())).findFirst();
    }

    /** Registra persona + paciente + subtipo + teléfonos en una sola transacción. Devuelve el id. */
    public int registrar(PacienteNuevo p) throws SQLException {
        if (DATOS_DE_MENTIRA && PRUEBA.stream().anyMatch(x -> x.documento().equals(p.numDocumento()))) {
            throw new IllegalArgumentException("Ya existe un paciente con el documento " + p.numDocumento() + ".");
        }
        // TODO real (fase 2): transacción con setAutoCommit(false), como FacturaService (plan, sección 9.5).
        // Si el documento es de un empleado, se reutiliza su persona y solo se crea el paciente (HU-05 caso 4).
        return 6;
    }
}
