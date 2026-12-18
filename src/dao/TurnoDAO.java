package dao;

import config.ConexionBD;
import modelo.FranjaLibre;
import modelo.TurnoNuevo;
import modelo.TurnoResumen;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a turno: pacientes sin cita (HU-09). El SQL lo entrega Kevin.
 * CORRECCIÓN ENTREGA 1 (obs. 5): el turno no guarda quién lo asignó (ASIGNA_TURNO era una actividad operativa).
 */
public class TurnoDAO {

    // Ficha -> ID: SQL_TURNO_SIGUIENTE_NUMERO | Parámetros: 1) fecha (LocalDate)
    //          Devuelve: siguiente (int): 1 + el mayor num_turno de esa fecha (1 si es el primero del día)
    private static final String SQL_TURNO_SIGUIENTE_NUMERO = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_TURNO_INSERTAR | Parámetros: 1) id del paciente 2) id del médico 3) id del tipo de consulta
    //          4) fecha (LocalDate) 5) num_turno (int)
    //          Hace: crea el turno 'en espera' con la hora actual como hora_asignacion.
    private static final String SQL_TURNO_INSERTAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_TURNO_LISTAR_DIA | Parámetros: 1) fecha (LocalDate)
    //          Devuelve: id_turno, num_turno, paciente, medico, tipo_consulta, hora_asignacion, estado
    //          (ordenados por num_turno)
    private static final String SQL_TURNO_LISTAR_DIA = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_TURNO_ATENDER | Parámetros: 1) id del turno (int)
    //          Hace: pasa a 'atendido' solo si está 'en espera' (HU-09 caso 3). Devuelve: filas afectadas (1 o 0)
    private static final String SQL_TURNO_ATENDER = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_TURNO_CANCELAR | Parámetros: 1) id del turno (int)
    //          Hace: pasa a 'cancelado' solo si está 'en espera'. Devuelve: filas afectadas (1 o 0)
    private static final String SQL_TURNO_CANCELAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_TURNO_MEDICO_LIBRE | Parámetros: 1) id de la especialidad (int) 2) día de la semana
    //          (int, 1 = lunes … 7 = domingo) 3) hora actual (LocalTime)
    //          Devuelve: id_medico, medico (nombre completo)
    //          Qué trae: médicos activos de esa especialidad cuyo horario de ese día cubre esa hora y que no
    //          tienen una atención abierta (sin hora de fin). Java toma el primero (HU-09 casos 1 y 2).
    private static final String SQL_TURNO_MEDICO_LIBRE = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    /** Paso 1 de asignar: el número que le toca al turno nuevo en esa fecha. Va dentro de la transacción. */
    public int siguienteNumero(Connection con, LocalDate fecha) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_TURNO_SIGUIENTE_NUMERO)) {
            ps.setObject(1, fecha);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("siguiente");
            }
        }
    }

    /** Paso 2 de asignar: crea el turno. */
    public void insertar(Connection con, TurnoNuevo t, LocalDate fecha, int numero) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_TURNO_INSERTAR)) {
            ps.setInt(1, t.getIdPaciente());
            ps.setInt(2, t.getIdMedico());
            ps.setInt(3, t.getIdTipoConsulta());
            ps.setObject(4, fecha);
            ps.setInt(5, numero);
            ps.executeUpdate();
        }
    }

    public List<TurnoResumen> delDia(LocalDate fecha) throws SQLException {
        List<TurnoResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_TURNO_LISTAR_DIA)) {
            ps.setObject(1, fecha);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new TurnoResumen(
                            rs.getInt("id_turno"),
                            rs.getInt("num_turno"),
                            rs.getString("paciente"),
                            rs.getString("medico"),
                            rs.getString("tipo_consulta"),
                            rs.getObject("hora_asignacion", LocalTime.class),
                            rs.getString("estado")));
                }
            }
        }
        return lista;
    }

    /** Paso 1 de pasar a consulta. Devuelve 0 si el turno ya no estaba en espera. */
    public int atender(Connection con, int idTurno) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_TURNO_ATENDER)) {
            ps.setInt(1, idTurno);
            return ps.executeUpdate();
        }
    }

    /** Devuelve las filas afectadas: 0 quiere decir que el turno ya no estaba en espera. */
    public int cancelar(int idTurno) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_TURNO_CANCELAR)) {
            ps.setInt(1, idTurno);
            return ps.executeUpdate();
        }
    }

    /** El médico libre ahora, o null si no hay ninguno. */
    public FranjaLibre medicoLibre(int idEspecialidad, LocalDate hoy, LocalTime ahora) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_TURNO_MEDICO_LIBRE)) {
            ps.setInt(1, idEspecialidad);
            ps.setInt(2, hoy.getDayOfWeek().getValue());      // 1 = lunes, igual que horario_medico.dia_semana
            ps.setObject(3, ahora);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;                              // HU-09 caso 2: nadie libre
                }
                return new FranjaLibre(rs.getInt("id_medico"), rs.getString("medico"), hoy, ahora);
            }
        }
    }
}
