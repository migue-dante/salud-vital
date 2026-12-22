package servicio;

import config.ConexionBD;
import config.ModoDatos;
import dao.AtencionDAO;
import modelo.AtencionActiva;
import modelo.Cargo;
import modelo.SubtipoPaciente;   // CORRECCIÓN ENTREGA 1 (obs. 3): la categoría ya no es un String

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Contrato 3: atención, servicios cargados y hora de fin (HU-10, HU-25). */
public class AtencionService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

    private final AtencionDAO atencionDAO = new AtencionDAO();

    // DATOS DE MENTIRA: cargos en memoria por atención, para probar la pantalla.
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
        if (!DATOS_DE_MENTIRA) {
            return atencionDAO.abiertas();
        }
        return List.of(
                new AtencionActiva(1, 2, "Carlos Andrés Pérez Gómez", SubtipoPaciente.CONVENIO, 2, "Consulta especializada",
                        "Paola Andrea Vélez Ríos", LocalTime.of(9, 32), FIN.get(1), "cita"),
                new AtencionActiva(2, 3, "Laura Sofía Mejía Díaz", SubtipoPaciente.PARTICULAR, 1, "Consulta general",
                        "Jorge Iván Rendón Castro", LocalTime.of(10, 5), FIN.get(2), "turno"));
    }

    public List<Cargo> cargos(int idAtencion) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return atencionDAO.cargos(idAtencion);
        }
        return List.copyOf(CARGOS.getOrDefault(idAtencion, List.of()));
    }

    /** Solo se puede cargar a una atención abierta (sin hora de fin). Se permite repetir un servicio (HU-10 caso 3). */
    public void agregarCargo(int idAtencion, int idServicio, String servicio, int cantidad, BigDecimal precio)
            throws SQLException {
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que 0.");
        }
        if (DATOS_DE_MENTIRA) {
            if (FIN.containsKey(idAtencion)) {
                throw new IllegalArgumentException(ATENCION_CERRADA);
            }
            List<Cargo> lista = CARGOS.get(idAtencion);
            if (lista == null) {
                lista = new ArrayList<>();
                CARGOS.put(idAtencion, lista);
            }
            lista.add(new Cargo(lista.size() + 1, servicio, cantidad, precio));
            return;
        }
        // Leer la hora de fin y cargar van en una transacción, para que nadie cierre la atención entre los dos pasos.
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN
            try {
                if (atencionDAO.horaFin(con, idAtencion) != null) {
                    throw new IllegalArgumentException(ATENCION_CERRADA);
                }
                atencionDAO.insertarCargo(con, idAtencion, idServicio, cantidad, precio);   // congela el precio
                con.commit();                                  // COMMIT
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // ROLLBACK
                throw e;
            }
        }
    }

    /** Cierra la atención. La hora de fin no puede ser anterior a la de inicio (HU-25 caso 2). */
    public void registrarFin(int idAtencion, LocalTime inicio, LocalTime fin) throws SQLException {
        // La base guarda el inicio con segundos y la pantalla escribe la hora como HH:mm: si terminó en el mismo
        // minuto en que empezó (17:45 frente a 17:45:32), el fin es la misma hora de inicio.
        if (fin.getHour() == inicio.getHour() && fin.getMinute() == inicio.getMinute()) {
            fin = inicio;
        }
        if (fin.isBefore(inicio)) {
            throw new IllegalArgumentException("La hora de fin no puede ser anterior a la hora de inicio ("
                    + util.Formato.hora(inicio) + ").");
        }
        if (DATOS_DE_MENTIRA) {
            FIN.put(idAtencion, fin);
            return;
        }
        // La restricción ck_atencion_horas de la tabla también lo impide, aunque alguien entre por pgAdmin.
        if (atencionDAO.registrarFin(idAtencion, fin) == 0) {
            throw new IllegalArgumentException("Esa atención ya tiene factura: no se puede cambiar su hora de fin.");
        }
    }

    private static final String ATENCION_CERRADA = "La atención ya terminó: no se le pueden cargar más servicios.";
}
