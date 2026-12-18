package dao;

import config.ConexionBD;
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
 * Los métodos que reciben un Connection son pasos de la transacción de PacienteService.registrar.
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

    private PacienteResumen mapear(ResultSet rs) throws SQLException {
        return new PacienteResumen(
                rs.getInt("id_persona"),
                rs.getString("num_documento"),
                rs.getString("nombre_completo"),
                SubtipoPaciente.desdeBD(rs.getString("categoria")));   // CORRECCIÓN ENTREGA 1 (obs. 3)
    }
}
