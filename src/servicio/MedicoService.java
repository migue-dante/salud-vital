package servicio;

import config.ConexionBD;
import config.ModoDatos;
import dao.MedicoDAO;
import dao.PersonaDAO;
import modelo.DatosPersona;
import modelo.FranjaLibre;
import modelo.HorarioMedico;
import modelo.MedicoNuevo;
import modelo.MedicoResumen;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Contrato 3: médicos, especialidades, horarios y disponibilidad (HU-02, HU-16). */
public class MedicoService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

    /** Cada cuánto se ofrece una hora para agendar dentro de una franja del horario (08:00, 08:30, 09:00…). */
    public static final Duration DURACION_CITA = Duration.ofMinutes(30);

    private final MedicoDAO medicoDAO = new MedicoDAO();
    private final PersonaDAO personaDAO = new PersonaDAO();

    public List<MedicoResumen> listar() throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return medicoDAO.listar();
        }
        return List.of(
                new MedicoResumen(201, "Jorge Iván Rendón Castro", "RM-10234", "Medicina general", true),
                new MedicoResumen(202, "Paola Andrea Vélez Ríos", "RM-20871", "Pediatría, Medicina general", true),
                new MedicoResumen(203, "Santiago Ospina Mora", "RM-31877", "Pediatría", true),
                new MedicoResumen(204, "Diana Carolina Ríos Peña", "RM-15520", "Medicina general", false));
    }

    /** Datos completos de un médico para editarlo, o null si no existe. */
    public MedicoNuevo cargar(int idMedico) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            MedicoDAO.DatosMedico d = medicoDAO.datos(idMedico);
            if (d == null) {
                return null;
            }
            return new MedicoNuevo(idMedico, d.getTipoDocumento(), d.getNumDocumento(), d.getNombres(),
                    d.getApellidos(), d.getRegistroMedico(), d.getAniosExperiencia(),
                    medicoDAO.especialidades(idMedico), d.getIdSupervisor(), medicoDAO.horarios(idMedico));
        }
        switch (idMedico) {                                    // DATOS DE MENTIRA
            case 201:
                return new MedicoNuevo(201, "CC", "16789012", "Jorge Iván", "Rendón Castro", "RM-10234", 14,
                        List.of(1), null, List.of(
                        new HorarioMedico(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                        new HorarioMedico(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                        new HorarioMedico(DayOfWeek.TUESDAY, LocalTime.of(14, 0), LocalTime.of(17, 0))));
            case 202:
                return new MedicoNuevo(202, "CC", "38765432", "Paola Andrea", "Vélez Ríos", "RM-20871", 9,
                        List.of(1, 2), 201, List.of(
                        new HorarioMedico(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)),
                        new HorarioMedico(DayOfWeek.WEDNESDAY, LocalTime.of(14, 0), LocalTime.of(18, 0)),
                        new HorarioMedico(DayOfWeek.FRIDAY, LocalTime.of(8, 0), LocalTime.of(12, 0))));
            case 203:
                return new MedicoNuevo(203, "CC", "1116543210", "Santiago", "Ospina Mora", "RM-31877", 4,
                        List.of(2), 202, List.of(
                        new HorarioMedico(DayOfWeek.TUESDAY, LocalTime.of(8, 0), LocalTime.of(12, 0))));
            case 204:
                return new MedicoNuevo(204, "CC", "31234567", "Diana Carolina", "Ríos Peña", "RM-15520", 20,
                        List.of(1), null, List.of(
                        new HorarioMedico(DayOfWeek.THURSDAY, LocalTime.of(8, 0), LocalTime.of(12, 0))));
            default:
                return null;
        }
    }

    /** Valida las reglas de HU-16 y guarda. Devuelve el id del médico. */
    public int guardar(MedicoNuevo m) throws SQLException {
        if (m.getIdEspecialidades().isEmpty() || m.getHorarios().isEmpty()) {
            throw new IllegalArgumentException("Un médico necesita al menos una especialidad y una franja de horario.");
        }
        if (m.getIdSupervisor() != null && m.getIdSupervisor() == m.getIdPersona()) {
            throw new IllegalArgumentException("Un médico no puede ser su propio supervisor.");
        }
        for (HorarioMedico h : m.getHorarios()) {
            if (!h.getDesde().isBefore(h.getHasta())) {
                throw new IllegalArgumentException("En " + HorarioMedico.nombreDia(h.getDia()) + " la hora de inicio debe ser antes de la de fin.");
            }
        }
        revisarCruces(m.getHorarios());
        if (DATOS_DE_MENTIRA) {
            return m.getIdPersona() == 0 ? 205 : m.getIdPersona();
        }
        DatosPersona persona = DatosPersona.de(m);
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN: persona + empleado + medico + N:M + horario
            try {
                int id = m.getIdPersona();
                if (id == 0) {
                    // Si la persona ya existe (por ejemplo, es paciente) se reutiliza: especialización solapada.
                    Integer existente = personaDAO.idPorDocumento(con, persona.getNumDocumento());
                    if (existente != null) {
                        id = existente;
                    } else {
                        id = personaDAO.insertar(con, persona);
                    }
                    medicoDAO.insertarEmpleado(con, id);       // si ya era empleado, la llave primaria lo rechaza
                    medicoDAO.insertar(con, id, m.getRegistroMedico().trim(), m.getAniosExperiencia(), m.getIdSupervisor());
                } else {
                    personaDAO.actualizarBasicos(con, id, persona);
                    medicoDAO.actualizar(con, id, m.getRegistroMedico().trim(), m.getAniosExperiencia(), m.getIdSupervisor());
                }
                medicoDAO.reemplazarEspecialidades(con, id, m.getIdEspecialidades());
                medicoDAO.reemplazarHorarios(con, id, m.getHorarios());
                con.commit();                                  // COMMIT
                return id;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // ROLLBACK: nada a medias
                throw e;
            }
        }
    }

    /**
     * Rechaza dos franjas del mismo día que se cruzan (08:00 a 12:00 con 10:00 a 14:00).
     * Se cruzan si cada una empieza antes de que termine la otra. Si una termina a las 12:00 y la otra
     * empieza a las 12:00, no se cruzan. Va en Java porque un CHECK solo mira una fila a la vez.
     */
    private void revisarCruces(List<HorarioMedico> horario) {
        for (int i = 0; i < horario.size(); i++) {
            for (int j = i + 1; j < horario.size(); j++) {
                HorarioMedico a = horario.get(i);
                HorarioMedico b = horario.get(j);
                boolean seCruzan = a.getDesde().isBefore(b.getHasta()) && b.getDesde().isBefore(a.getHasta());
                if (a.getDia() == b.getDia() && seCruzan) {
                    throw new IllegalArgumentException(HorarioMedico.nombreDia(a.getDia())
                            + " tiene dos franjas que se cruzan: " + a.getDesde() + " a " + a.getHasta()
                            + " y " + b.getDesde() + " a " + b.getHasta() + ".");
                }
            }
        }
    }

    /** Cuántas citas programadas quedarían por fuera del horario nuevo (HU-16 caso 2). */
    public int citasAfectadas(int idMedico, List<HorarioMedico> horarioNuevo) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return idMedico == 202 ? 2 : 0;
        }
        int afectadas = 0;
        for (LocalDateTime cita : medicoDAO.citasFuturas(idMedico, LocalDate.now())) {
            if (!cabeEnHorario(cita, horarioNuevo)) {
                afectadas++;
            }
        }
        return afectadas;
    }

    /** true si la hora de la cita está dentro de alguna franja de ese día de la semana. */
    private static boolean cabeEnHorario(LocalDateTime cita, List<HorarioMedico> horario) {
        LocalTime hora = cita.toLocalTime();
        for (HorarioMedico h : horario) {
            if (h.getDia() == cita.getDayOfWeek() && !hora.isBefore(h.getDesde()) && hora.isBefore(h.getHasta())) {
                return true;
            }
        }
        return false;
    }

    /** Un médico no se borra, se desactiva (HU-16 caso 3): cambia empleado.activo. */
    public void cambiarActivo(int idMedico, boolean activo) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            medicoDAO.cambiarActivo(idMedico, activo);
        }
    }

    /**
     * Horas libres de los médicos activos de una especialidad en una fecha (HU-02).
     * La base da el horario de ese día y las horas ya tomadas; Java parte cada franja en bloques de
     * DURACION_CITA y quita las ocupadas y, si la fecha es hoy, las que ya pasaron.
     */
    public List<FranjaLibre> disponibles(int idEspecialidad, LocalDate fecha) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return disponiblesDeLaBase(idEspecialidad, fecha);
        }
        List<FranjaLibre> lista = new ArrayList<>();           // DATOS DE MENTIRA
        if (idEspecialidad == 1) {
            agregar(lista, 201, "Jorge Iván Rendón Castro", fecha, "08:30", "09:00", "10:30", "11:30", "14:30", "15:00");
            agregar(lista, 202, "Paola Andrea Vélez Ríos", fecha, "14:00", "15:30", "16:00", "17:00");
        } else if (idEspecialidad == 2) {
            agregar(lista, 202, "Paola Andrea Vélez Ríos", fecha, "14:00", "15:30", "16:00", "17:00");
            agregar(lista, 203, "Santiago Ospina Mora", fecha, "08:00", "09:00", "10:00");
        }
        return lista;                          // Odontología (3) sin médicos: HU-02 caso 2
    }

    private List<FranjaLibre> disponiblesDeLaBase(int idEspecialidad, LocalDate fecha) throws SQLException {
        List<MedicoDAO.FranjaDelDia> franjas = medicoDAO.horarioDelDia(idEspecialidad, fecha.getDayOfWeek());
        Set<String> ocupadas = medicoDAO.horasOcupadas(fecha);
        LocalDateTime ahora = LocalDateTime.now();
        List<FranjaLibre> lista = new ArrayList<>();
        for (MedicoDAO.FranjaDelDia f : franjas) {
            for (LocalTime h = f.getDesde(); !h.plus(DURACION_CITA).isAfter(f.getHasta()); h = h.plus(DURACION_CITA)) {
                boolean yaPaso = LocalDateTime.of(fecha, h).isBefore(ahora);
                if (!yaPaso && !ocupadas.contains(MedicoDAO.clave(f.getIdMedico(), h))) {
                    lista.add(new FranjaLibre(f.getIdMedico(), f.getMedico(), fecha, h));
                }
                if (h.plus(DURACION_CITA).isBefore(h)) {
                    break;                                     // la franja llega a medianoche: no dar la vuelta
                }
            }
        }
        return lista;                                          // vacía = HU-02 caso 2 (no hay médicos)
    }

    private static void agregar(List<FranjaLibre> lista, int id, String nombre, LocalDate fecha, String... horas) {
        for (String h : horas) {
            lista.add(new FranjaLibre(id, nombre, fecha, LocalTime.parse(h)));
        }
    }
}
