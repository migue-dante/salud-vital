package dao;

import config.ConexionBD;
import modelo.CitaNueva;
import modelo.CitaResumen;
import modelo.EstadoCita;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla cita. El SQL está en bd/03_consultas.sql (mismo ID que la constante).
 * Los métodos que reciben un Connection se usan dentro de una transacción del servicio:
 * no abren ni cierran la conexión, para que todo quede en el mismo commit o rollback.
 */
public class CitaDAO {

    // Ficha -> ID: SQL_CITA_CHOQUE | Parámetros: 1) id del médico (int) 2) fecha (LocalDate) 3) hora (LocalTime)
    //          Devuelve: cantidad (citas activas de ese médico en esa fecha y hora)
    private static final String SQL_CITA_CHOQUE = """
            SELECT COUNT(*) AS cantidad
            FROM cita
            WHERE id_medico = ?
              AND fecha = ?
              AND hora_programada = ?
              AND estado IN ('programada', 'en curso')
            """;

    // Ficha -> ID: SQL_CITA_INSERTAR | Parámetros: 1) id del paciente 2) id del médico 3) id del tipo de consulta
    //          4) fecha (LocalDate) 5) hora (LocalTime)
    //          Hace: crea la cita en estado 'programada', con la fecha y hora actuales como fecha_creacion.
    //          El id_cita generado lo pide Java (ver insertar).
    //          CORRECCIÓN ENTREGA 1 (obs. 4 y 5): se quitó el parámetro "id de la recepcionista".
    //          Antes era el 4.º y la fecha y la hora iban en 5 y 6. La relación REGISTRA (RECEPCIONISTA–CITA)
    //          era una actividad operativa y RECEPCIONISTA un rol, así que la cita ya no tiene id_recepcionista.
    private static final String SQL_CITA_INSERTAR = """
            INSERT INTO cita (id_paciente, id_medico, id_tipo_consulta, fecha, hora_programada, estado, fecha_creacion)
            VALUES (?, ?, ?, ?, ?, 'programada', LOCALTIMESTAMP(0))
            """;

    // Ficha -> ID: SQL_CITA_CANCELAR | Parámetros: 1) motivo (String) 2) id de la cita (int)
    //          Hace: pasa a 'cancelada' solo si está 'programada', con la fecha de cancelación.
    //          Devuelve: filas afectadas (1 si se canceló, 0 si no estaba programada)
    private static final String SQL_CITA_CANCELAR = """
            UPDATE cita
            SET estado = 'cancelada',
                fecha_cancelacion = LOCALTIMESTAMP(0),
                motivo_cancelacion = ?
            WHERE id_cita = ?
              AND estado = 'programada'
            """;

    // Ficha -> ID: SQL_CITA_LISTAR_DIA | Parámetros: 1) fecha (LocalDate)
    //          Devuelve: id_cita, hora_programada, paciente, medico, tipo_consulta, estado (ordenadas por hora)
    private static final String SQL_CITA_LISTAR_DIA = """
            SELECT id_cita,
                   hora_programada,
                   paciente,
                   medico,
                   tipo_consulta,
                   estado
            FROM v_citas_detalle
            WHERE fecha = ?
            ORDER BY hora_programada, medico
            """;

    // Ficha -> ID: SQL_CITA_LLEGADA | Parámetros: 1) id de la cita (int)
    //          Hace: pasa a 'en curso' con la hora actual como hora_llegada, solo si está 'programada' (HU-08).
    //          Devuelve: filas afectadas (1 si se registró, 0 si la cita ya no estaba programada)
    private static final String SQL_CITA_LLEGADA = """
            UPDATE cita
            SET estado = 'en curso',
                hora_llegada = LOCALTIME(0)
            WHERE id_cita = ?
              AND estado = 'programada'
            """;

    // Ficha -> ID: SQL_CITA_NO_ASISTIO | Parámetros: 1) id de la cita (int)
    //          Hace: pasa a 'no asistio' solo si está 'programada' (HU-08 caso 3).
    //          Devuelve: filas afectadas (1 o 0)
    private static final String SQL_CITA_NO_ASISTIO = """
            UPDATE cita
            SET estado = 'no asistio'
            WHERE id_cita = ?
              AND estado = 'programada'
            """;

    /** true si el médico ya tiene una cita activa a esa hora (HU-06 caso 2). Va dentro de la transacción. */
    public boolean existeChoque(Connection con, int idMedico, LocalDate fecha, LocalTime hora) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_CITA_CHOQUE)) {
            ps.setInt(1, idMedico);
            ps.setObject(2, fecha);                 // LocalDate entra directo a una columna DATE
            ps.setObject(3, hora);                  // LocalTime entra directo a una columna TIME
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("cantidad") > 0;
            }
        }
    }

    /** Crea la cita y devuelve su id. Va dentro de la transacción. */
    // CORRECCIÓN ENTREGA 1 (obs. 4 y 5): antes era insertar(con, c, idRecepcionista).
    public int insertar(Connection con, CitaNueva c) throws SQLException {
        // Con el arreglo {"id_cita"}, PostgreSQL devuelve la llave que generó (no hay que escribir nada más en el SQL)
        try (PreparedStatement ps = Sql.preparar(con, SQL_CITA_INSERTAR, new String[]{"id_cita"})) {
            ps.setInt(1, c.getIdPaciente());
            ps.setInt(2, c.getIdMedico());
            ps.setInt(3, c.getIdTipoConsulta());
            ps.setObject(4, c.getFecha());             // CORRECCIÓN ENTREGA 1: antes era el parámetro 5
            ps.setObject(5, c.getHora());              // CORRECCIÓN ENTREGA 1: antes era el parámetro 6
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    /** Devuelve las filas afectadas: 0 quiere decir que la cita ya no estaba programada (HU-07 caso 2). */
    public int cancelar(int idCita, String motivo) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_CITA_CANCELAR)) {
            ps.setString(1, motivo);
            ps.setInt(2, idCita);
            return ps.executeUpdate();
        }
    }

    /** Paso 1 de registrar la llegada: la cita pasa a en curso. Devuelve 0 si ya no estaba programada. */
    public int registrarLlegada(Connection con, int idCita) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_CITA_LLEGADA)) {
            ps.setInt(1, idCita);
            return ps.executeUpdate();
        }
    }

    /** Devuelve las filas afectadas: 0 quiere decir que la cita ya no estaba programada. */
    public int marcarNoAsistio(int idCita) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_CITA_NO_ASISTIO)) {
            ps.setInt(1, idCita);
            return ps.executeUpdate();
        }
    }

    public List<CitaResumen> delDia(LocalDate fecha) throws SQLException {
        List<CitaResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_CITA_LISTAR_DIA)) {
            ps.setObject(1, fecha);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        }
        return lista;
    }

    private CitaResumen mapear(ResultSet rs) throws SQLException {
        return new CitaResumen(
                rs.getInt("id_cita"),
                rs.getObject("hora_programada", LocalTime.class),
                rs.getString("paciente"),
                rs.getString("medico"),
                rs.getString("tipo_consulta"),
                EstadoCita.desdeBD(rs.getString("estado")));   // 'no asistio' -> NO_ASISTIO
    }
}
