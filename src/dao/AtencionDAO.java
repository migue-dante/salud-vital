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
 * Acceso a atencion y cargo (HU-08 a HU-11). El SQL está en bd/03_consultas.sql.
 * Una atención nace de una cita (CitaService.registrarLlegada) o de un turno (TurnoService.iniciarAtencion),
 * siempre dentro de la transacción de ese servicio.
 */
public class AtencionDAO {

    // Ficha -> ID: SQL_ATENCION_INSERTAR_CITA | Parámetros: 1) id de la cita (int)
    //          Hace: crea la atención de esa cita con la hora actual como hora_inicio (id_turno vacío).
    //          El id_atencion generado lo pide Java.
    private static final String SQL_ATENCION_INSERTAR_CITA = """
            INSERT INTO atencion (id_cita, hora_inicio)
            VALUES (?, LOCALTIME(0))
            """;

    // Ficha -> ID: SQL_ATENCION_INSERTAR_TURNO | Parámetros: 1) id del turno (int)
    //          Hace: igual, pero para un turno (id_cita vacío).
    private static final String SQL_ATENCION_INSERTAR_TURNO = """
            INSERT INTO atencion (id_turno, hora_inicio)
            VALUES (?, LOCALTIME(0))
            """;

    // Ficha -> ID: SQL_ATENCION_ABIERTAS | Parámetros: ninguno
    //          Devuelve: id_atencion, id_paciente, paciente (nombre completo), categoria, id_tipo_consulta,
    //                    tipo_consulta, medico (nombre completo), hora_inicio, hora_fin (null si no ha terminado),
    //                    origen ('cita' o 'turno')
    //          Qué trae: las atenciones de hoy que todavía no tienen factura, ordenadas por hora_inicio.
    //          La fecha de hoy se compara con la fecha de su cita o de su turno.
    private static final String SQL_ATENCION_ABIERTAS = """
            SELECT va.id_atencion,
                   va.id_paciente,
                   CONCAT_WS(' ', pp.primer_nombre, pp.segundo_nombre, pp.primer_apellido, pp.segundo_apellido) AS paciente,
                   pa.categoria,
                   va.id_tipo_consulta,
                   tc.nombre AS tipo_consulta,
                   CONCAT_WS(' ', pm.primer_nombre, pm.segundo_nombre, pm.primer_apellido, pm.segundo_apellido) AS medico,
                   va.hora_inicio,
                   va.hora_fin,
                   va.origen
            FROM v_atencion_detalle va
            JOIN paciente pa ON pa.id_persona = va.id_paciente
            JOIN persona pp ON pp.id_persona = va.id_paciente
            JOIN persona pm ON pm.id_persona = va.id_medico
            JOIN tipo_consulta tc ON tc.id_tipo_consulta = va.id_tipo_consulta
            WHERE va.fecha = CURRENT_DATE
              AND NOT EXISTS (
                    SELECT 1
                    FROM factura f
                    WHERE f.id_atencion = va.id_atencion)
            ORDER BY va.hora_inicio
            """;

    // Ficha -> ID: SQL_ATENCION_CARGOS | Parámetros: 1) id de la atención (int)
    //          Devuelve: id_cargo, servicio (nombre del servicio adicional), cantidad, precio_aplicado
    //          (ordenados por fecha_hora)
    private static final String SQL_ATENCION_CARGOS = """
            SELECT cg.id_cargo,
                   s.nombre AS servicio,
                   cg.cantidad,
                   cg.precio_aplicado
            FROM cargo cg
            JOIN servicio_adicional s ON s.id_servicio = cg.id_servicio
            WHERE cg.id_atencion = ?
            ORDER BY cg.fecha_hora, cg.id_cargo
            """;

    // Ficha -> ID: SQL_ATENCION_HORA_FIN | Parámetros: 1) id de la atención (int)
    //          Devuelve: hora_fin (null si sigue abierta). Ninguna fila si la atención no existe.
    private static final String SQL_ATENCION_HORA_FIN = """
            SELECT hora_fin
            FROM atencion
            WHERE id_atencion = ?
            FOR UPDATE
            """;

    // Ficha -> ID: SQL_CARGO_INSERTAR | Parámetros: 1) id de la atención 2) id del servicio adicional
    //          3) cantidad (int) 4) precio aplicado (BigDecimal, el precio vigente que mostró la pantalla)
    //          Hace: carga el servicio con la fecha y hora actuales (HU-10).
    private static final String SQL_CARGO_INSERTAR = """
            INSERT INTO cargo (id_atencion, id_servicio, fecha_hora, cantidad, precio_aplicado)
            VALUES (?, ?, LOCALTIMESTAMP(0), ?, ?)
            """;

    // Ficha -> ID: SQL_ATENCION_REGISTRAR_FIN | Parámetros: 1) hora de fin (LocalTime) 2) id de la atención
    //          Hace: guarda la hora de fin, solo si la atención todavía no tiene factura (se puede corregir antes).
    //          Devuelve: filas afectadas (1 o 0)
    private static final String SQL_ATENCION_REGISTRAR_FIN = """
            UPDATE atencion
            SET hora_fin = ?
            WHERE id_atencion = ?
              AND NOT EXISTS (
                    SELECT 1
                    FROM factura f
                    WHERE f.id_atencion = atencion.id_atencion)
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
