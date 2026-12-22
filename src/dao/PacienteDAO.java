package dao;

import config.ConexionBD;
import modelo.PacienteNuevo;
import modelo.PacienteResumen;
import modelo.SubtipoPaciente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a paciente y sus subtipos (paciente_afiliado, paciente_convenio). El SQL está en bd/03_consultas.sql.
 * Los métodos que reciben un Connection son pasos de las transacciones de PacienteService (registrar y actualizar).
 */
public class PacienteDAO {

    // Ficha -> ID: SQL_PACIENTE_BUSCAR | Parámetros: 1) texto (String, se busca con LIKE)
    //          Devuelve: id_persona, num_documento, nombre_completo, categoria
    //          CORRECCIÓN ENTREGA 1 (obs. 3): "categoria" es el discriminador de la especialización
    //          de PACIENTE ('afiliado', 'particular' o 'convenio'), una columna de paciente.
    //          Ya no sale de un JOIN con una tabla tipo_paciente, que se eliminó del modelo.
    private static final String SQL_PACIENTE_BUSCAR = """
            SELECT pa.id_persona,
                   pe.num_documento,
                   CONCAT_WS(' ', pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) AS nombre_completo,
                   pa.categoria
            FROM paciente pa
            JOIN persona pe ON pe.id_persona = pa.id_persona
            WHERE CONCAT_WS(' ', pe.num_documento, pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) ILIKE ?
            ORDER BY pe.primer_apellido, pe.primer_nombre
            """;

    // Ficha -> ID: SQL_PACIENTE_POR_DOCUMENTO | Parámetros: 1) número de documento exacto (String)
    //          Devuelve: id_persona, num_documento, nombre_completo, categoria (ninguna fila si no es paciente)
    private static final String SQL_PACIENTE_POR_DOCUMENTO = """
            SELECT pa.id_persona,
                   pe.num_documento,
                   CONCAT_WS(' ', pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) AS nombre_completo,
                   pa.categoria
            FROM paciente pa
            JOIN persona pe ON pe.id_persona = pa.id_persona
            WHERE pe.num_documento = ?
            """;

    // Ficha -> ID: SQL_PACIENTE_EXISTE | Parámetros: 1) id_persona (int)
    //          Devuelve: cantidad (1 si esa persona ya es paciente, 0 si no)
    private static final String SQL_PACIENTE_EXISTE = """
            SELECT COUNT(*) AS cantidad
            FROM paciente
            WHERE id_persona = ?
            """;

    // Ficha -> ID: SQL_PACIENTE_INSERTAR | Parámetros: 1) id_persona (int) 2) categoria ('afiliado',
    //          'particular' o 'convenio') 3) id del codeudor (int o null)
    //          Hace: crea el paciente con la fecha de hoy como fecha_registro.
    private static final String SQL_PACIENTE_INSERTAR = """
            INSERT INTO paciente (id_persona, categoria, fecha_registro, id_codeudor)
            VALUES (?, ?, CURRENT_DATE, ?)
            """;

    // Ficha -> ID: SQL_PACIENTE_INSERTAR_AFILIADO | Parámetros: 1) id_persona (int) 2) id_aseguradora (int)
    //          3) num_afiliacion (String) 4) fecha_afiliacion (LocalDate). Subtipo AFILIADO (corrección 3).
    private static final String SQL_PACIENTE_INSERTAR_AFILIADO = """
            INSERT INTO paciente_afiliado (id_persona, id_aseguradora, num_afiliacion, fecha_afiliacion)
            VALUES (?, ?, ?, ?)
            """;

    // Ficha -> ID: SQL_PACIENTE_INSERTAR_CONVENIO | Parámetros: 1) id_persona (int) 2) id_convenio (int)
    //          Subtipo CONVENIO (corrección 3).
    private static final String SQL_PACIENTE_INSERTAR_CONVENIO = """
            INSERT INTO paciente_convenio (id_persona, id_convenio)
            VALUES (?, ?)
            """;

    // Ficha -> ID: SQL_PACIENTE_CARGAR | Parámetros: 1) id_persona (int)
    //          Devuelve: las columnas de persona, categoria, id_codeudor, id_aseguradora, num_afiliacion,
    //          fecha_afiliacion, id_convenio (en NULL las del subtipo que no le toca)
    private static final String SQL_PACIENTE_CARGAR = """
            SELECT pe.tipo_documento,
                   pe.num_documento,
                   pe.primer_nombre,
                   pe.segundo_nombre,
                   pe.primer_apellido,
                   pe.segundo_apellido,
                   pe.fecha_nacimiento,
                   pe.sexo,
                   pe.email,
                   pe.calle,
                   pe.barrio,
                   pe.ciudad,
                   pa.categoria,
                   pa.id_codeudor,
                   af.id_aseguradora,
                   af.num_afiliacion,
                   af.fecha_afiliacion,
                   co.id_convenio
            FROM paciente pa
            JOIN persona pe ON pe.id_persona = pa.id_persona
            LEFT JOIN paciente_afiliado af ON af.id_persona = pa.id_persona
            LEFT JOIN paciente_convenio co ON co.id_persona = pa.id_persona
            WHERE pa.id_persona = ?
            """;

    // Ficha -> ID: SQL_PACIENTE_POR_ID | Parámetros: 1) id_persona (int)
    //          Devuelve: id_persona, num_documento, nombre_completo, categoria
    private static final String SQL_PACIENTE_POR_ID = """
            SELECT pa.id_persona,
                   pe.num_documento,
                   CONCAT_WS(' ', pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) AS nombre_completo,
                   pa.categoria
            FROM paciente pa
            JOIN persona pe ON pe.id_persona = pa.id_persona
            WHERE pa.id_persona = ?
            """;

    // Ficha -> ID: SQL_PACIENTE_ACTUALIZAR | Parámetros: 1) categoria 2) id del codeudor (int o null) 3) id_persona
    //          Devuelve: filas afectadas (1, o 0 si ya no es paciente)
    private static final String SQL_PACIENTE_ACTUALIZAR = """
            UPDATE paciente
            SET categoria = ?,
                id_codeudor = ?
            WHERE id_persona = ?
            """;

    // Ficha -> ID: SQL_PACIENTE_BORRAR_AFILIADO | Parámetros: 1) id_persona (int)
    private static final String SQL_PACIENTE_BORRAR_AFILIADO = """
            DELETE FROM paciente_afiliado
            WHERE id_persona = ?
            """;

    // Ficha -> ID: SQL_PACIENTE_BORRAR_CONVENIO | Parámetros: 1) id_persona (int)
    private static final String SQL_PACIENTE_BORRAR_CONVENIO = """
            DELETE FROM paciente_convenio
            WHERE id_persona = ?
            """;

    public List<PacienteResumen> buscar(String texto) throws SQLException {
        List<PacienteResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_BUSCAR)) {
            ps.setString(1, "%" + texto + "%");   // el % lo agrega Java, no la consulta
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));        // lee las columnas exactas de la ficha
                }
            }
        }
        return lista;
    }

    /** El paciente con ese documento, o null si no es paciente. */
    public PacienteResumen porDocumento(String documento) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_POR_DOCUMENTO)) {
            ps.setString(1, documento);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
                return null;
            }
        }
    }

    /** El paciente con ese id, o null si no es paciente. */
    public PacienteResumen porId(int idPersona) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_POR_ID)) {
            ps.setInt(1, idPersona);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapear(rs);
                }
                return null;
            }
        }
    }

    /** Todos los datos del paciente para el formulario de edición, o null si no es paciente. */
    public PacienteNuevo cargar(int idPersona, List<String> telefonos) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_CARGAR)) {
            ps.setInt(1, idPersona);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new PacienteNuevo(
                        rs.getString("tipo_documento"), rs.getString("num_documento"),
                        rs.getString("primer_nombre"), rs.getString("segundo_nombre"),
                        rs.getString("primer_apellido"), rs.getString("segundo_apellido"),
                        rs.getObject("fecha_nacimiento", LocalDate.class), rs.getString("sexo"),
                        rs.getString("email"), rs.getString("calle"), rs.getString("barrio"), rs.getString("ciudad"),
                        telefonos, SubtipoPaciente.desdeBD(rs.getString("categoria")),
                        rs.getObject("id_aseguradora", Integer.class), rs.getString("num_afiliacion"),
                        rs.getObject("fecha_afiliacion", LocalDate.class),
                        rs.getObject("id_convenio", Integer.class), rs.getObject("id_codeudor", Integer.class));
            }
        }
    }

    /** true si esa persona ya está registrada como paciente. Va dentro de la transacción. */
    public boolean existe(Connection con, int idPersona) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_EXISTE)) {
            ps.setInt(1, idPersona);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt("cantidad") > 0;
            }
        }
    }

    public void insertar(Connection con, int idPersona, SubtipoPaciente categoria, Integer idCodeudor)
            throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_INSERTAR)) {
            ps.setInt(1, idPersona);
            ps.setString(2, categoria.getValorBD());              // CORRECCIÓN ENTREGA 1 (obs. 3)
            ps.setObject(3, idCodeudor, Types.INTEGER);        // null = sin codeudor
            ps.executeUpdate();
        }
    }

    public void insertarAfiliado(Connection con, int idPersona, int idAseguradora, String numAfiliacion,
                                 LocalDate fechaAfiliacion) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_INSERTAR_AFILIADO)) {
            ps.setInt(1, idPersona);
            ps.setInt(2, idAseguradora);
            ps.setString(3, numAfiliacion);
            ps.setObject(4, fechaAfiliacion);
            ps.executeUpdate();
        }
    }

    public void insertarConvenio(Connection con, int idPersona, int idConvenio) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_INSERTAR_CONVENIO)) {
            ps.setInt(1, idPersona);
            ps.setInt(2, idConvenio);
            ps.executeUpdate();
        }
    }

    /** Cambia la categoría y el codeudor. Devuelve las filas afectadas (0 si no es paciente). */
    public int actualizar(Connection con, int idPersona, SubtipoPaciente categoria, Integer idCodeudor)
            throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_ACTUALIZAR)) {
            ps.setString(1, categoria.getValorBD());
            ps.setObject(2, idCodeudor, Types.INTEGER);        // null = sin codeudor
            ps.setInt(3, idPersona);
            return ps.executeUpdate();
        }
    }

    /** Quita al paciente de la subtabla en la que esté, para poder guardarlo en la de su categoría nueva. */
    public void borrarSubtipo(Connection con, int idPersona) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_BORRAR_AFILIADO)) {
            ps.setInt(1, idPersona);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = Sql.preparar(con, SQL_PACIENTE_BORRAR_CONVENIO)) {
            ps.setInt(1, idPersona);
            ps.executeUpdate();
        }
    }

    private PacienteResumen mapear(ResultSet rs) throws SQLException {
        return new PacienteResumen(
                rs.getInt("id_persona"),
                rs.getString("num_documento"),
                rs.getString("nombre_completo"),
                SubtipoPaciente.desdeBD(rs.getString("categoria")));   // CORRECCIÓN ENTREGA 1 (obs. 3)
    }
}
