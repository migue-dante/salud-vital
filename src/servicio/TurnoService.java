package servicio;

import modelo.TurnoNuevo;
import modelo.TurnoResumen;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Contrato 3: turnos de pacientes sin cita (HU-09). */
public class TurnoService {

    public int asignar(TurnoNuevo t) throws SQLException {
        return 1;                                // DATOS DE MENTIRA
    }

    public List<TurnoResumen> enEspera(LocalDate fecha) throws SQLException {
        return List.of(new TurnoResumen(1, 1, "Laura Sofía Mejía Díaz",
                "Jorge Iván Rendón Castro", "en espera"));   // DATOS DE MENTIRA
    }

    /** Crea la atención de un turno en espera. Devuelve el id de la atención. */
    public int iniciarAtencion(int idTurno) throws SQLException {
        return 2;
    }
}
