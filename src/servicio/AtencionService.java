package servicio;

import modelo.Cargo;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;

/** Contrato 3: atención, servicios cargados y hora de fin (HU-10). */
public class AtencionService {

    public List<Cargo> cargos(int idAtencion) throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por CargoDAO.
        return List.of(
                new Cargo(1, "Laboratorio clínico", 1, new BigDecimal("35000")),
                new Cargo(2, "Vacuna", 1, new BigDecimal("10000")));
    }

    /** Solo se puede cargar a una atención abierta (sin hora de fin). Se permite repetir un servicio. */
    public void agregarCargo(int idAtencion, int idServicio, int cantidad) throws SQLException {
    }

    public void registrarFin(int idAtencion, LocalTime hora) throws SQLException {
    }
}
