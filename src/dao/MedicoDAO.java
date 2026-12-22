package dao;

import config.ConexionBD;
import modelo.HorarioMedico;
import modelo.MedicoResumen;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Acceso a empleado, medico, medico_especialidad y horario_medico (HU-02, HU-16). El SQL está en bd/03_consultas.sql.
 * Los métodos que reciben un Connection son pasos de la transacción de MedicoService.guardar.
 */
public class MedicoDAO {

    /** Una franja del horario de un médico en un día concreto (para calcular la disponibilidad). */
    public static class FranjaDelDia {
        private final int idMedico;
        private final String medico;
        private final LocalTime desde;
        private final LocalTime hasta;

        public FranjaDelDia(int idMedico, String medico, LocalTime desde, LocalTime hasta) {
            this.idMedico = idMedico;
            this.medico = medico;
            this.desde = desde;
            this.hasta = hasta;
        }

        public int getIdMedico() {
            return idMedico;
        }

        public String getMedico() {
            return medico;
        }

        public LocalTime getDesde() {
            return desde;
        }

        public LocalTime getHasta() {
            return hasta;
        }
    }

    /** Los datos guardados de un médico, tal como salen de la base, para llenar el formulario. */
    public static class DatosMedico {
        private final String tipoDocumento;
        private final String numDocumento;
        private final String nombres;
        private final String apellidos;
        private final String registroMedico;
        private final int aniosExperiencia;
        private final Integer idSupervisor;

        public DatosMedico(String tipoDocumento, String numDocumento, String nombres, String apellidos, String registroMedico, int aniosExperiencia, Integer idSupervisor) {
            this.tipoDocumento = tipoDocumento;
            this.numDocumento = numDocumento;
            this.nombres = nombres;
            this.apellidos = apellidos;
            this.registroMedico = registroMedico;
            this.aniosExperiencia = aniosExperiencia;
            this.idSupervisor = idSupervisor;
        }

        public String getTipoDocumento() {
            return tipoDocumento;
        }

        public String getNumDocumento() {
            return numDocumento;
        }

        public String getNombres() {
            return nombres;
        }

        public String getApellidos() {
            return apellidos;
        }

        public String getRegistroMedico() {
            return registroMedico;
        }

        public int getAniosExperiencia() {
            return aniosExperiencia;
        }

        public Integer getIdSupervisor() {
            return idSupervisor;
        }
    }

    // Ficha -> ID: SQL_MEDICO_LISTAR | Parámetros: ninguno
    //          Devuelve: id_persona, nombre_completo, registro_medico, especialidades (los nombres en un solo
    //                    texto, separados por coma), activo (el del empleado). Ordenados por nombre.
    private static final String SQL_MEDICO_LISTAR = """
            SELECT m.id_persona,
                   CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS nombre_completo,
                   m.registro_medico,
                   COALESCE((SELECT STRING_AGG(e.nombre, ', ' ORDER BY e.nombre)
                             FROM medico_especialidad me
                             JOIN especialidad e ON e.id_especialidad = me.id_especialidad
                             WHERE me.id_medico = m.id_persona), '') AS especialidades,
                   em.activo
            FROM medico m
            JOIN empleado em ON em.id_persona = m.id_persona
            JOIN persona p ON p.id_persona = m.id_persona
            ORDER BY p.primer_nombre, p.primer_apellido
            """;

    // Ficha -> ID: SQL_MEDICO_DATOS | Parámetros: 1) id del médico (int)
    //          Devuelve: tipo_documento, num_documento, primer_nombre, segundo_nombre, primer_apellido,
    //                    segundo_apellido, registro_medico, anios_experiencia, id_supervisor (null si no tiene)
    private static final String SQL_MEDICO_DATOS = """
            SELECT p.tipo_documento,
                   p.num_documento,
                   p.primer_nombre,
                   p.segundo_nombre,
                   p.primer_apellido,
                   p.segundo_apellido,
                   m.registro_medico,
                   m.anios_experiencia,
                   m.id_supervisor
            FROM medico m
            JOIN persona p ON p.id_persona = m.id_persona
            WHERE m.id_persona = ?
            """;

    // Ficha -> ID: SQL_MEDICO_ESPECIALIDADES | Parámetros: 1) id del médico | Devuelve: id_especialidad
    private static final String SQL_MEDICO_ESPECIALIDADES = """
            SELECT id_especialidad
            FROM medico_especialidad
            WHERE id_medico = ?
            ORDER BY id_especialidad
            """;

    // Ficha -> ID: SQL_MEDICO_HORARIOS | Parámetros: 1) id del médico
    //          Devuelve: dia_semana (1 a 7), hora_inicio, hora_fin (ordenados por día y hora)
    private static final String SQL_MEDICO_HORARIOS = """
            SELECT dia_semana,
                   hora_inicio,
                   hora_fin
            FROM horario_medico
            WHERE id_medico = ?
            ORDER BY dia_semana, hora_inicio
            """;

    // Ficha -> ID: SQL_EMPLEADO_INSERTAR | Parámetros: 1) id_persona (int)
    //          Hace: crea el empleado activo con la fecha de hoy como fecha_contratacion y sin salario
    //          (bd/ESQUEMA.md, decisión abierta 2).
    private static final String SQL_EMPLEADO_INSERTAR = """
            INSERT INTO empleado (id_persona, fecha_contratacion, salario, activo)
            VALUES (?, CURRENT_DATE, NULL, TRUE)
            """;

    // Ficha -> ID: SQL_MEDICO_INSERTAR | Parámetros: 1) id_persona 2) registro_medico 3) anios_experiencia (int)
    //          4) id del supervisor (int o null)
    private static final String SQL_MEDICO_INSERTAR = """
            INSERT INTO medico (id_persona, registro_medico, anios_experiencia, id_supervisor)
            VALUES (?, ?, ?, ?)
            """;

    // Ficha -> ID: SQL_MEDICO_ACTUALIZAR | Parámetros: 1) registro_medico 2) anios_experiencia 3) id del
    //          supervisor (o null) 4) id_persona del médico
    private static final String SQL_MEDICO_ACTUALIZAR = """
            UPDATE medico
            SET registro_medico = ?,
                anios_experiencia = ?,
                id_supervisor = ?
            WHERE id_persona = ?
            """;

    // Ficha -> ID: SQL_MEDICO_BORRAR_ESPECIALIDADES | Parámetros: 1) id del médico
    //          Hace: borra sus especialidades (se vuelven a insertar las de la pantalla).
    private static final String SQL_MEDICO_BORRAR_ESPECIALIDADES = """
            DELETE FROM medico_especialidad
            WHERE id_medico = ?
            """;

    // Ficha -> ID: SQL_MEDICO_INSERTAR_ESPECIALIDAD | Parámetros: 1) id del médico 2) id de la especialidad
    private static final String SQL_MEDICO_INSERTAR_ESPECIALIDAD = """
            INSERT INTO medico_especialidad (id_medico, id_especialidad)
            VALUES (?, ?)
            """;

    // Ficha -> ID: SQL_MEDICO_BORRAR_HORARIOS | Parámetros: 1) id del médico
    private static final String SQL_MEDICO_BORRAR_HORARIOS = """
            DELETE FROM horario_medico
            WHERE id_medico = ?
            """;

    // Ficha -> ID: SQL_MEDICO_INSERTAR_HORARIO | Parámetros: 1) id del médico 2) dia_semana (int, 1 a 7)
    //          3) hora_inicio (LocalTime) 4) hora_fin (LocalTime)
    private static final String SQL_MEDICO_INSERTAR_HORARIO = """
            INSERT INTO horario_medico (id_medico, dia_semana, hora_inicio, hora_fin)
            VALUES (?, ?, ?, ?)
            """;

    // Ficha -> ID: SQL_MEDICO_CITAS_FUTURAS | Parámetros: 1) id del médico 2) fecha de hoy (LocalDate)
    //          Devuelve: fecha, hora_programada de sus citas 'programada' desde esa fecha en adelante.
    //          Java cuenta cuáles quedarían por fuera del horario nuevo (HU-16 caso 2).
    private static final String SQL_MEDICO_CITAS_FUTURAS = """
            SELECT fecha,
                   hora_programada
            FROM cita
            WHERE id_medico = ?
              AND fecha >= ?
              AND estado = 'programada'
            ORDER BY fecha, hora_programada
            """;

    // Ficha -> ID: SQL_EMPLEADO_CAMBIAR_ACTIVO | Parámetros: 1) activo (boolean) 2) id_persona
    //          Un médico no se borra, se desactiva (HU-16 caso 3).
    private static final String SQL_EMPLEADO_CAMBIAR_ACTIVO = """
            UPDATE empleado
            SET activo = ?
            WHERE id_persona = ?
            """;

    // Ficha -> ID: SQL_MEDICO_HORARIO_DIA | Parámetros: 1) id de la especialidad (int) 2) dia_semana (int, 1 a 7)
    //          Devuelve: id_medico, medico (nombre completo), hora_inicio, hora_fin
    //          Qué trae: las franjas de ese día de los médicos activos que tienen esa especialidad,
    //          ordenadas por médico y hora. Java las parte en bloques de 30 minutos (HU-02).
    private static final String SQL_MEDICO_HORARIO_DIA = """
            SELECT vm.id_medico,
                   vm.medico,
                   h.hora_inicio,
                   h.hora_fin
            FROM v_medicos_especialidad vm
            JOIN horario_medico h ON h.id_medico = vm.id_medico
            WHERE vm.id_especialidad = ?
              AND h.dia_semana = ?
              AND vm.activo
            ORDER BY vm.medico, h.hora_inicio
            """;

    // Ficha -> ID: SQL_MEDICO_HORAS_OCUPADAS | Parámetros: 1) fecha (LocalDate)
    //          Devuelve: id_medico, hora_programada de las citas activas ('programada' o 'en curso') de ese día.
    //          Java quita esas horas de la disponibilidad.
    private static final String SQL_MEDICO_HORAS_OCUPADAS = """
            SELECT id_medico,
                   hora_programada
            FROM cita
            WHERE fecha = ?
              AND estado IN ('programada', 'en curso')
            """;

    public List<MedicoResumen> listar() throws SQLException {
        List<MedicoResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new MedicoResumen(
                        rs.getInt("id_persona"),
                        rs.getString("nombre_completo"),
                        rs.getString("registro_medico"),
                        rs.getString("especialidades"),
                        rs.getBoolean("activo")));
            }
        }
        return lista;
    }

    /** Datos del formulario; null si no existe ese médico. */
    public DatosMedico datos(int idMedico) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_DATOS)) {
            ps.setInt(1, idMedico);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new DatosMedico(
                        rs.getString("tipo_documento"),
                        rs.getString("num_documento"),
                        unir(rs.getString("primer_nombre"), rs.getString("segundo_nombre")),
                        unir(rs.getString("primer_apellido"), rs.getString("segundo_apellido")),
                        rs.getString("registro_medico"),
                        rs.getInt("anios_experiencia"),
                        rs.getObject("id_supervisor", Integer.class));
            }
        }
    }

    public List<Integer> especialidades(int idMedico) throws SQLException {
        List<Integer> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_ESPECIALIDADES)) {
            ps.setInt(1, idMedico);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(rs.getInt("id_especialidad"));
                }
            }
        }
        return lista;
    }

    public List<HorarioMedico> horarios(int idMedico) throws SQLException {
        List<HorarioMedico> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_HORARIOS)) {
            ps.setInt(1, idMedico);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new HorarioMedico(
                            DayOfWeek.of(rs.getInt("dia_semana")),     // 1 = lunes … 7 = domingo
                            rs.getObject("hora_inicio", LocalTime.class),
                            rs.getObject("hora_fin", LocalTime.class)));
                }
            }
        }
        return lista;
    }

    /** Paso 2 de crear un médico (después de la persona): el supertipo EMPLEADO. */
    public void insertarEmpleado(Connection con, int idPersona) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_EMPLEADO_INSERTAR)) {
            ps.setInt(1, idPersona);
            ps.executeUpdate();
        }
    }

    /** Paso 3 de crear un médico: el subtipo MEDICO. */
    public void insertar(Connection con, int idPersona, String registro, int anios, Integer idSupervisor)
            throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_INSERTAR)) {
            ps.setInt(1, idPersona);
            ps.setString(2, registro);
            ps.setInt(3, anios);
            ps.setObject(4, idSupervisor, Types.INTEGER);    // null = sin supervisor
            ps.executeUpdate();
        }
    }

    public void actualizar(Connection con, int idPersona, String registro, int anios, Integer idSupervisor)
            throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_ACTUALIZAR)) {
            ps.setString(1, registro);
            ps.setInt(2, anios);
            ps.setObject(3, idSupervisor, Types.INTEGER);
            ps.setInt(4, idPersona);
            ps.executeUpdate();
        }
    }

    /** Las especialidades del médico quedan iguales a las de la pantalla (borrar y volver a insertar). */
    public void reemplazarEspecialidades(Connection con, int idMedico, List<Integer> idEspecialidades)
            throws SQLException {
        try (PreparedStatement borrar = Sql.preparar(con, SQL_MEDICO_BORRAR_ESPECIALIDADES)) {
            borrar.setInt(1, idMedico);
            borrar.executeUpdate();
        }
        try (PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_INSERTAR_ESPECIALIDAD)) {
            for (int idEspecialidad : idEspecialidades) {
                ps.setInt(1, idMedico);
                ps.setInt(2, idEspecialidad);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** El horario del médico queda igual al de la pantalla (borrar y volver a insertar). */
    public void reemplazarHorarios(Connection con, int idMedico, List<HorarioMedico> horarios) throws SQLException {
        try (PreparedStatement borrar = Sql.preparar(con, SQL_MEDICO_BORRAR_HORARIOS)) {
            borrar.setInt(1, idMedico);
            borrar.executeUpdate();
        }
        try (PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_INSERTAR_HORARIO)) {
            for (HorarioMedico h : horarios) {
                ps.setInt(1, idMedico);
                ps.setInt(2, h.getDia().getValue());
                ps.setObject(3, h.getDesde());
                ps.setObject(4, h.getHasta());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<LocalDateTime> citasFuturas(int idMedico, LocalDate hoy) throws SQLException {
        List<LocalDateTime> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_CITAS_FUTURAS)) {
            ps.setInt(1, idMedico);
            ps.setObject(2, hoy);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(LocalDateTime.of(
                            rs.getObject("fecha", LocalDate.class),
                            rs.getObject("hora_programada", LocalTime.class)));
                }
            }
        }
        return lista;
    }

    public void cambiarActivo(int idMedico, boolean activo) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_EMPLEADO_CAMBIAR_ACTIVO)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idMedico);
            ps.executeUpdate();
        }
    }

    public List<FranjaDelDia> horarioDelDia(int idEspecialidad, DayOfWeek dia) throws SQLException {
        List<FranjaDelDia> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_HORARIO_DIA)) {
            ps.setInt(1, idEspecialidad);
            ps.setInt(2, dia.getValue());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new FranjaDelDia(
                            rs.getInt("id_medico"),
                            rs.getString("medico"),
                            rs.getObject("hora_inicio", LocalTime.class),
                            rs.getObject("hora_fin", LocalTime.class)));
                }
            }
        }
        return lista;
    }

    /** Las horas ya tomadas ese día, como "idMedico@hora" (por ejemplo "201@08:30"). */
    public Set<String> horasOcupadas(LocalDate fecha) throws SQLException {
        Set<String> ocupadas = new HashSet<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_MEDICO_HORAS_OCUPADAS)) {
            ps.setObject(1, fecha);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ocupadas.add(clave(rs.getInt("id_medico"), rs.getObject("hora_programada", LocalTime.class)));
                }
            }
        }
        return ocupadas;
    }

    public static String clave(int idMedico, LocalTime hora) {
        return idMedico + "@" + hora;
    }

    private static String unir(String primero, String segundo) {
        return segundo == null || segundo.isBlank() ? primero : primero + " " + segundo;
    }
}
