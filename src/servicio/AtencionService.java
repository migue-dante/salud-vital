package servicio;

import modelo.AtencionActiva;
import modelo.Cargo;
import modelo.SubtipoPaciente;   // CORRECCIÓN ENTREGA 1 (obs. 3): la categoría ya no es un String

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Contrato 3: atención, servicios cargados y hora de fin (HU-10, HU-11). */
public class AtencionService {

    // DATOS DE MENTIRA: cargos en memoria por atención, para probar la pantalla. Se reemplaza por CargoDAO.
    private static final Map<Integer, List<Cargo>> CARGOS = new HashMap<>();
    private static final Map<Integer, LocalTime> FIN = new HashMap<>();

    static {
        CARGOS.put(1, new ArrayList<>(List.of(
                new Cargo(1, "Laboratorio clínico", 1, new BigDecimal("35000")),
                new Cargo(2, "Vacuna", 1, new BigDecimal("10000")))));
        CARGOS.put(2, new ArrayList<>());
    }

    /** Atenciones abiertas (sin factura) de hoy, vengan de una cita o de un turno. */
    public List<AtencionActiva> enCurso() throws SQLException {
        return List.of(
                new AtencionActiva(1, 2, "Carlos Andrés Pérez Gómez", SubtipoPaciente.CONVENIO, 2, "Consulta especializada",
                        "Paola Andrea Vélez Ríos", LocalTime.of(9, 32), FIN.get(1), "cita"),
                new AtencionActiva(2, 3, "Laura Sofía Mejía Díaz", SubtipoPaciente.PARTICULAR, 1, "Consulta general",
                        "Jorge Iván Rendón Castro", LocalTime.of(10, 5), FIN.get(2), "turno"));
    }

    public List<Cargo> cargos(int idAtencion) throws SQLException {
        return List.copyOf(CARGOS.getOrDefault(idAtencion, List.of()));
    }

    /** Solo se puede cargar a una atención abierta (sin hora de fin). Se permite repetir un servicio (HU-10 caso 3). */
    public void agregarCargo(int idAtencion, int idServicio, String servicio, int cantidad, BigDecimal precio)
            throws SQLException {
        if (FIN.containsKey(idAtencion)) {
            throw new IllegalArgumentException("La atención ya terminó: no se le pueden cargar más servicios.");
        }
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que 0.");
        }
        // Real: guardar el cargo con fecha y hora actuales y el precio vigente del servicio (consulta de Kevin).
        List<Cargo> lista = CARGOS.computeIfAbsent(idAtencion, k -> new ArrayList<>());
        lista.add(new Cargo(lista.size() + 1, servicio, cantidad, precio));
    }

    /** Cierra la atención. La hora de fin no puede ser anterior a la de inicio (HU-11 caso 5). */
    public void registrarFin(int idAtencion, LocalTime inicio, LocalTime fin) throws SQLException {
        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException("La hora de fin no puede ser anterior a la hora de inicio ("
                    + util.Formato.hora(inicio) + ").");
        }
        // Real: guardar la hora de fin (consulta de Kevin); la restricción CHECK de la tabla también lo impide.
        FIN.put(idAtencion, fin);
    }
}
