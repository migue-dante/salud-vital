package dao;

import config.ConexionBD;
import modelo.AtencionActiva;
import modelo.Cargo;
import modelo.SubtipoPaciente;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a atencion y cargo (HU-08 a HU-11). El SQL lo entrega Kevin.
 * Una atención nace de una cita (CitaService.registrarLlegada) o de un turno (TurnoService.iniciarAtencion),
 * siempre dentro de la transacción de ese servicio.
 */
public class AtencionDAO {

    // Ficha -> ID: SQL_ATENCION_INSERTAR_CITA | Parámetros: 1) id de la cita (int)
    //          Hace: crea la atención de esa cita con la hora actual como hora_inicio (id_turno vacío).
    //          El id_atencion generado lo pide Java.
    private static final String SQL_ATENCION_INSERTAR_CITA = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_ATENCION_INSERTAR_TURNO | Parámetros: 1) id del turno (int)
    //          Hace: igual, pero para un turno (id_cita vacío).
    private static final String SQL_ATENCION_INSERTAR_TURNO = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_ATENCION_ABIERTAS | Parámetros: ninguno
    //          Devuelve: id_atencion, id_paciente, paciente (nombre completo), categoria, id_tipo_consulta,
    //                    tipo_consulta, medico (nombre completo), hora_inicio, hora_fin (null si no ha terminado),
    //                    origen ('cita' o 'turno')
    //          Qué trae: las atenciones de hoy que todavía no tienen factura, ordenadas por hora_inicio.
    //          La fecha de hoy se compara con la fecha de su cita o de su turno.
    private static final String SQL_ATENCION_ABIERTAS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_ATENCION_CARGOS | Parámetros: 1) id de la atención (int)
    //          Devuelve: id_cargo, servicio (nombre del servicio adicional), cantidad, precio_aplicado
    //          (ordenados por fecha_hora)
    private static final String SQL_ATENCION_CARGOS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_ATENCION_HORA_FIN | Parámetros: 1) id de la atención (int)
    //          Devuelve: hora_fin (null si sigue abierta). Ninguna fila si la atención no existe.
    private static final String SQL_ATENCION_HORA_FIN = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_CARGO_INSERTAR | Parámetros: 1) id de la atención 2) id del servicio adicional
    //          3) cantidad (int) 4) precio aplicado (BigDecimal, el precio vigente que mostró la pantalla)
    //          Hace: carga el servicio con la fecha y hora actuales (HU-10).
    private static final String SQL_CARGO_INSERTAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_ATENCION_REGISTRAR_FIN | Parámetros: 1) hora de fin (LocalTime) 2) id de la atención
    //          Hace: guarda la hora de fin, solo si la atención todavía no tiene factura (se puede corregir antes).
    //          Devuelve: filas afectadas (1 o 0)
    private static final String SQL_ATENCION_REGISTRAR_FIN = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    /** Paso 2 de registrar la llegada: crea la atención de la cita y devuelve su id. */
    public int insertarDesdeCita(Connection con, int idCita) throws SQLException {
        return insertar(con, SQL_ATENCION_INSERTAR_CITA, idCita);
    }

    /** Paso 2 de pasar un turno a consulta: crea la atención del turno y devuelve su id. */
    public int insertarDesdeTurno(Connection con, int idTurno) throws SQLException {
        return insertar(con, SQL_ATENCION_INSERTAR_TURNO, idTurno);
    }

    private int insertar(Connection con, String sql, int idOrigen) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, sql, new String[]{"id_atencion"})) {
            ps.setInt(1, idOrigen);
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    public List<AtencionActiva> abiertas() throws SQLException {
        List<AtencionActiva> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_ATENCION_ABIERTAS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new AtencionActiva(
                        rs.getInt("id_atencion"),
                        rs.getInt("id_paciente"),
                        rs.getString("paciente"),
                        SubtipoPaciente.desdeBD(rs.getString("categoria")),
                        rs.getInt("id_tipo_consulta"),
                        rs.getString("tipo_consulta"),
                        rs.getString("medico"),
                        rs.getObject("hora_inicio", LocalTime.class),
                        rs.getObject("hora_fin", LocalTime.class),
                        rs.getString("origen")));
            }
        }
        return lista;
    }

    public List<Cargo> cargos(int idAtencion) throws SQLException {
        List<Cargo> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_ATENCION_CARGOS)) {
            ps.setInt(1, idAtencion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new Cargo(
                            rs.getInt("id_cargo"),
                            rs.getString("servicio"),
                            rs.getInt("cantidad"),
                            rs.getBigDecimal("precio_aplicado")));
                }
            }
        }
        return lista;
    }

    /** Paso 1 de cargar un servicio: la hora de fin (null = sigue abierta). Va dentro de la transacción. */
    public LocalTime horaFin(Connection con, int idAtencion) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_ATENCION_HORA_FIN)) {
            ps.setInt(1, idAtencion);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("No existe esa atención.");
                }
                return rs.getObject("hora_fin", LocalTime.class);
            }
        }
    }

    /** Paso 2 de cargar un servicio. */
    public void insertarCargo(Connection con, int idAtencion, int idServicio, int cantidad, BigDecimal precio)
            throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_CARGO_INSERTAR)) {
            ps.setInt(1, idAtencion);
            ps.setInt(2, idServicio);
            ps.setInt(3, cantidad);
            ps.setBigDecimal(4, precio);
            ps.executeUpdate();
        }
    }

    /** Devuelve las filas afectadas: 0 quiere decir que la atención ya tiene factura. */
    public int registrarFin(int idAtencion, LocalTime fin) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_ATENCION_REGISTRAR_FIN)) {
            ps.setObject(1, fin);
            ps.setInt(2, idAtencion);
            return ps.executeUpdate();
        }
    }
}
