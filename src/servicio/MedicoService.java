package servicio;

import modelo.FranjaLibre;
import modelo.MedicoNuevo;
import modelo.MedicoResumen;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Contrato 3: médicos, especialidades, horarios y disponibilidad (HU-02, HU-16). */
public class MedicoService {

    public List<MedicoResumen> listar() throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por MedicoDAO cuando Kevin entregue SQL_MEDICO_LISTAR.
        return List.of(
                new MedicoResumen(201, "Jorge Iván Rendón Castro", "RM-10234", "Medicina general", true),
                new MedicoResumen(202, "Paola Andrea Vélez Ríos", "RM-20871", "Pediatría, Medicina general", true));
    }

    public int guardar(MedicoNuevo m) throws SQLException {
        // TODO real (fase 2): transacción persona + empleado + medico + especialidades.
        return 203;
    }

    public List<FranjaLibre> disponibles(int idEspecialidad, LocalDate fecha) throws SQLException {
        // DATOS DE MENTIRA: se reemplaza cuando Kevin entregue SQL_MEDICO_DISPONIBLES.
        return List.of(
                new FranjaLibre(201, "Jorge Iván Rendón Castro", fecha, LocalTime.of(8, 0)),
                new FranjaLibre(201, "Jorge Iván Rendón Castro", fecha, LocalTime.of(8, 30)),
                new FranjaLibre(202, "Paola Andrea Vélez Ríos", fecha, LocalTime.of(14, 0)));
    }
}
