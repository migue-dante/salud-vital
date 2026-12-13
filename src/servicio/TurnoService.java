package servicio;

import modelo.FranjaLibre;
import modelo.TurnoNuevo;
import modelo.TurnoResumen;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Contrato 3: turnos de pacientes sin cita (HU-09). */
public class TurnoService {

    /** Crea el turno en estado "en espera". Devuelve el número de turno del día. */
    public int asignar(TurnoNuevo t) throws SQLException {
        return SIGUIENTE.getAndIncrement();      // DATOS DE MENTIRA: real, guardar el turno y devolver su número del día
    }

    private static final AtomicInteger SIGUIENTE = new AtomicInteger(8);   // DATOS DE MENTIRA

    /** El médico de esa especialidad que está libre ahora mismo, si hay alguno (HU-09 casos 1 y 2). */
    public Optional<FranjaLibre> medicoLibreAhora(int idEspecialidad) throws SQLException {
        // DATOS DE MENTIRA: real, médico activo con horario ahora y sin cita ni turno en curso.
        LocalDate hoy = LocalDate.now();
        return switch (idEspecialidad) {
            case 1 -> Optional.of(new FranjaLibre(201, "Jorge Iván Rendón Castro", hoy, LocalTime.of(10, 30)));
            case 2 -> Optional.of(new FranjaLibre(203, "Santiago Ospina Mora", hoy, LocalTime.of(11, 0)));
            default -> Optional.empty();
        };
    }

    public List<TurnoResumen> delDia(LocalDate fecha) throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por TurnoDAO.
        return List.of(
                new TurnoResumen(4, 4, "Andrés Felipe Torres Lozano", "Jorge Iván Rendón Castro",
                        "Consulta general", LocalTime.of(7, 40), "atendido"),
                new TurnoResumen(5, 5, "Hernán Torres Quintero", "Paola Andrea Vélez Ríos",
                        "Consulta general", LocalTime.of(8, 5), "cancelado"),
                new TurnoResumen(6, 6, "Laura Sofía Mejía Díaz", "Jorge Iván Rendón Castro",
                        "Consulta general", LocalTime.of(8, 50), "en espera"),
                new TurnoResumen(7, 7, "Carlos Andrés Pérez Gómez", "Paola Andrea Vélez Ríos",
                        "Consulta especializada", LocalTime.of(9, 10), "en espera"));
    }

    /** El paciente entra a consulta: el turno pasa a "atendido" y se crea la atención (HU-09 caso 3). Devuelve el id de la atención. */
    public int iniciarAtencion(int idTurno) throws SQLException {
        return 2;
    }

    public void cancelar(int idTurno) throws SQLException {
        // Real: cancelar solo si el turno sigue "en espera" (consulta de Kevin).
    }
}
