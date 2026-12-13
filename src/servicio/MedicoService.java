package servicio;

import modelo.FranjaLibre;
import modelo.HorarioMedico;
import modelo.MedicoNuevo;
import modelo.MedicoResumen;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Contrato 3: médicos, especialidades, horarios y disponibilidad (HU-02, HU-16). */
public class MedicoService {

    public List<MedicoResumen> listar() throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por MedicoDAO cuando Kevin entregue SQL_MEDICO_LISTAR.
        return List.of(
                new MedicoResumen(201, "Jorge Iván Rendón Castro", "RM-10234", "Medicina general", true),
                new MedicoResumen(202, "Paola Andrea Vélez Ríos", "RM-20871", "Pediatría, Medicina general", true),
                new MedicoResumen(203, "Santiago Ospina Mora", "RM-31877", "Pediatría", true),
                new MedicoResumen(204, "Diana Carolina Ríos Peña", "RM-15520", "Medicina general", false));
    }

    /** Datos completos de un médico para editarlo. */
    public Optional<MedicoNuevo> cargar(int idMedico) throws SQLException {
        // DATOS DE MENTIRA
        return switch (idMedico) {
            case 201 -> Optional.of(new MedicoNuevo(201, "CC", "16789012", "Jorge Iván", "Rendón Castro", "RM-10234", 14,
                    List.of(1), null, List.of(
                    new HorarioMedico(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                    new HorarioMedico(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                    new HorarioMedico(DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(17, 0)))));
            case 202 -> Optional.of(new MedicoNuevo(202, "CC", "38765432", "Paola Andrea", "Vélez Ríos", "RM-20871", 9,
                    List.of(1, 2), 201, List.of(
                    new HorarioMedico(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                    new HorarioMedico(DayOfWeek.WEDNESDAY, LocalTime.of(14, 0), LocalTime.of(18, 0)),
                    new HorarioMedico(DayOfWeek.FRIDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)))));
            case 203 -> Optional.of(new MedicoNuevo(203, "CC", "1116543210", "Santiago", "Ospina Mora", "RM-31877", 4,
                    List.of(2), 202, List.of(
                    new HorarioMedico(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)))));
            case 204 -> Optional.of(new MedicoNuevo(204, "CC", "31234567", "Diana Carolina", "Ríos Peña", "RM-15520", 20,
                    List.of(1), null, List.of(
                    new HorarioMedico(DayOfWeek.THURSDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)))));
            default -> Optional.empty();
        };
    }

    /** Valida las reglas de HU-16 y guarda. Devuelve el id del médico. */
    public int guardar(MedicoNuevo m) throws SQLException {
        if (m.idEspecialidades().isEmpty() || m.horarios().isEmpty()) {
            throw new IllegalArgumentException("Un médico necesita al menos una especialidad y una franja de horario.");
        }
        if (m.idSupervisor() != null && m.idSupervisor() == m.idPersona()) {
            throw new IllegalArgumentException("Un médico no puede ser su propio supervisor.");
        }
        for (HorarioMedico h : m.horarios()) {
            if (!h.desde().isBefore(h.hasta())) {
                throw new IllegalArgumentException("En " + HorarioMedico.nombreDia(h.dia()) + " la hora de inicio debe ser antes de la de fin.");
            }
        }
        // TODO real (fase 2): transacción persona + empleado + medico + especialidades + horarios.
        return m.idPersona() == 0 ? 205 : m.idPersona();
    }

    /** Cuántas citas programadas quedarían por fuera del horario nuevo (HU-16 caso 2). */
    public int citasAfectadas(int idMedico, List<HorarioMedico> horarioNuevo) throws SQLException {
        // DATOS DE MENTIRA: real, contar las citas programadas futuras que no caen en ninguna franja nueva.
        return idMedico == 202 ? 2 : 0;
    }

    public void cambiarActivo(int idMedico, boolean activo) throws SQLException {
        // TODO real: cambiar el estado del empleado (un médico no se borra, se desactiva: HU-16 caso 3).
    }

    /** Horas libres de los médicos activos de una especialidad en una fecha (HU-02). */
    public List<FranjaLibre> disponibles(int idEspecialidad, LocalDate fecha) throws SQLException {
        // DATOS DE MENTIRA: se reemplaza cuando Kevin entregue SQL_MEDICO_DISPONIBLES.
        List<FranjaLibre> lista = new ArrayList<>();
        if (idEspecialidad == 1) {
            agregar(lista, 201, "Jorge Iván Rendón Castro", fecha, "08:30", "09:00", "10:30", "11:30", "14:30", "15:00");
            agregar(lista, 202, "Paola Andrea Vélez Ríos", fecha, "14:00", "15:30", "16:00", "17:00");
        } else if (idEspecialidad == 2) {
            agregar(lista, 202, "Paola Andrea Vélez Ríos", fecha, "14:00", "15:30", "16:00", "17:00");
            agregar(lista, 203, "Santiago Ospina Mora", fecha, "08:00", "09:00", "10:00");
        }
        return lista;                          // Odontología (3) sin médicos: HU-02 caso 2
    }

    private static void agregar(List<FranjaLibre> lista, int id, String nombre, LocalDate fecha, String... horas) {
        for (String h : horas) {
            lista.add(new FranjaLibre(id, nombre, fecha, LocalTime.parse(h)));
        }
    }
}
