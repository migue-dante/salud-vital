package servicio;

import config.ConexionBD;
import config.ModoDatos;
import dao.AtencionDAO;
import dao.TurnoDAO;
import modelo.FranjaLibre;
import modelo.TurnoNuevo;
import modelo.TurnoResumen;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Contrato 3: turnos de pacientes sin cita (HU-09). */
public class TurnoService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

    private static int siguiente = 8;                             // DATOS DE MENTIRA

    private final TurnoDAO turnoDAO = new TurnoDAO();
    private final AtencionDAO atencionDAO = new AtencionDAO();

    /**
     * Crea el turno en estado "en espera". Devuelve el número de turno del día.
     * Sacar el número y guardar el turno van en una transacción; si dos recepcionistas sacan el mismo
     * número a la vez, uq_turno_numero rechaza el segundo y no queda nada a medias.
     */
    public int asignar(TurnoNuevo t) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            int numero = siguiente;
            siguiente = siguiente + 1;
            return numero;
        }
        LocalDate hoy = LocalDate.now();
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN
            try {
                int numero = turnoDAO.siguienteNumero(con, hoy);
                turnoDAO.insertar(con, t, hoy, numero);
                con.commit();                                  // COMMIT
                return numero;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // ROLLBACK
                throw e;
            }
        }
    }

    /** El médico de esa especialidad que está libre ahora mismo, o null si no hay (HU-09 casos 1 y 2). */
    public FranjaLibre medicoLibreAhora(int idEspecialidad) throws SQLException {
        LocalDate hoy = LocalDate.now();
        if (!DATOS_DE_MENTIRA) {
            return turnoDAO.medicoLibre(idEspecialidad, hoy, LocalTime.now().withSecond(0).withNano(0));
        }
        switch (idEspecialidad) {                              // DATOS DE MENTIRA
            case 1:
                return new FranjaLibre(201, "Jorge Iván Rendón Castro", hoy, LocalTime.of(10, 30));
            case 2:
                return new FranjaLibre(203, "Santiago Ospina Mora", hoy, LocalTime.of(11, 0));
            default:
                return null;
        }
    }

    public List<TurnoResumen> delDia(LocalDate fecha) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return turnoDAO.delDia(fecha);
        }
        return List.of(                                        // DATOS DE MENTIRA
                new TurnoResumen(4, 4, "Andrés Felipe Torres Lozano", "Jorge Iván Rendón Castro",
                        "Consulta general", LocalTime.of(7, 40), "atendido"),
                new TurnoResumen(5, 5, "Hernán Torres Quintero", "Paola Andrea Vélez Ríos",
                        "Consulta general", LocalTime.of(8, 5), "cancelado"),
                new TurnoResumen(6, 6, "Laura Sofía Mejía Díaz", "Jorge Iván Rendón Castro",
                        "Consulta general", LocalTime.of(8, 50), "en espera"),
                new TurnoResumen(7, 7, "Carlos Andrés Pérez Gómez", "Paola Andrea Vélez Ríos",
                        "Consulta especializada", LocalTime.of(9, 10), "en espera"));
    }

    /**
     * El paciente entra a consulta: el turno pasa a "atendido" y se crea la atención (HU-09 caso 3).
     * Las dos escrituras van en una transacción. Devuelve el id de la atención.
     */
    public int iniciarAtencion(int idTurno) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return 2;
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN
            try {
                if (turnoDAO.atender(con, idTurno) == 0) {
                    throw new IllegalArgumentException("Solo un turno en espera puede pasar a consulta.");
                }
                int idAtencion = atencionDAO.insertarDesdeTurno(con, idTurno);
                con.commit();                                  // COMMIT
                return idAtencion;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // ROLLBACK: el turno sigue en espera
                throw e;
            }
        }
    }

    public void cancelar(int idTurno) throws SQLException {
        if (!DATOS_DE_MENTIRA && turnoDAO.cancelar(idTurno) == 0) {
            throw new IllegalArgumentException("Solo se puede cancelar un turno en espera.");
        }
    }
}
