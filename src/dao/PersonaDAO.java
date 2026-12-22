package dao;

import config.ConexionBD;
import modelo.DatosPersona;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a persona y telefono_persona (supertipo de PACIENTE y EMPLEADO). El SQL de cada constante está en bd/03_consultas.sql con el mismo ID.
 * Los métodos que reciben un Connection son pasos de una transacción (registrar o editar paciente, guardar
 * médico): usan la conexión del servicio y no la cierran.
 */
public class PersonaDAO {

    // Ficha -> ID: SQL_PERSONA_POR_DOCUMENTO | Parámetros: 1) número de documento (String)
    //          Devuelve: id_persona (ninguna fila si no existe). El número es único (uq_persona_documento).
    private static final String SQL_PERSONA_POR_DOCUMENTO = """
            SELECT id_persona
            FROM persona
            WHERE num_documento = ?
            """;

    // Ficha -> ID: SQL_PERSONA_INSERTAR | Parámetros: 1) tipo_documento 2) num_documento 3) primer_nombre
    //          4) segundo_nombre (o null) 5) primer_apellido 6) segundo_apellido (o null) 7) fecha_nacimiento
    //          (LocalDate o null) 8) sexo ('F', 'M' o null) 9) email (o null) 10) calle 11) barrio 12) ciudad
    //          (las tres o null). Hace: crea la persona. El id_persona generado lo pide Java.
    private static final String SQL_PERSONA_INSERTAR = """
            INSERT INTO persona (tipo_documento, num_documento, primer_nombre, segundo_nombre, primer_apellido,
                                 segundo_apellido, fecha_nacimiento, sexo, email, calle, barrio, ciudad)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    // Ficha -> ID: SQL_PERSONA_INSERTAR_TELEFONO | Parámetros: 1) id_persona (int) 2) teléfono (String)
    private static final String SQL_PERSONA_INSERTAR_TELEFONO = """
            INSERT INTO telefono_persona (id_persona, telefono)
            VALUES (?, ?)
            """;

    // Ficha -> ID: SQL_PERSONA_ACTUALIZAR_BASICOS | Parámetros: 1) tipo_documento 2) num_documento
    //          3) primer_nombre 4) segundo_nombre (o null) 5) primer_apellido 6) segundo_apellido (o null)
    //          7) id_persona. Hace: corrige documento y nombre (formulario de médicos, HU-16).
    private static final String SQL_PERSONA_ACTUALIZAR_BASICOS = """
            UPDATE persona
            SET tipo_documento = ?,
                num_documento = ?,
                primer_nombre = ?,
                segundo_nombre = ?,
                primer_apellido = ?,
                segundo_apellido = ?
            WHERE id_persona = ?
            """;

    // Ficha -> ID: SQL_PERSONA_TELEFONOS | Parámetros: 1) id_persona (int) | Devuelve: telefono (una fila por cada uno)
    private static final String SQL_PERSONA_TELEFONOS = """
            SELECT telefono
            FROM telefono_persona
            WHERE id_persona = ?
            ORDER BY telefono
            """;

    // Ficha -> ID: SQL_PERSONA_ACTUALIZAR | Parámetros: los 12 de SQL_PERSONA_INSERTAR en el mismo orden y
    //          13) id_persona. Hace: corrige los datos de la persona (editar paciente, HU-05 caso 6).
    private static final String SQL_PERSONA_ACTUALIZAR = """
            UPDATE persona
            SET tipo_documento = ?,
                num_documento = ?,
                primer_nombre = ?,
                segundo_nombre = ?,
                primer_apellido = ?,
                segundo_apellido = ?,
                fecha_nacimiento = ?,
                sexo = ?,
                email = ?,
                calle = ?,
                barrio = ?,
                ciudad = ?
            WHERE id_persona = ?
            """;

    // Ficha -> ID: SQL_PERSONA_BORRAR_TELEFONOS | Parámetros: 1) id_persona (int)
    private static final String SQL_PERSONA_BORRAR_TELEFONOS = """
            DELETE FROM telefono_persona
            WHERE id_persona = ?
            """;

    /** El id de la persona con ese documento, o null si no existe (HU-05 caso 4: un empleado que llega como paciente). */
    public Integer idPorDocumento(Connection con, String numero) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PERSONA_POR_DOCUMENTO)) {
            ps.setString(1, numero);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("id_persona");
                }
                return null;
            }
        }
    }

    /** Crea la persona y devuelve su id. */
    public int insertar(Connection con, DatosPersona p) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PERSONA_INSERTAR, new String[]{"id_persona"})) {
            ponerDatos(ps, p);
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    /** Corrige todos los datos de la persona. */
    public void actualizar(Connection con, int idPersona, DatosPersona p) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PERSONA_ACTUALIZAR)) {
            ponerDatos(ps, p);
            ps.setInt(13, idPersona);
            ps.executeUpdate();
        }
    }

    /** Los parámetros 1 a 12, iguales en el INSERT y en el UPDATE de persona. */
    private void ponerDatos(PreparedStatement ps, DatosPersona p) throws SQLException {
        ps.setString(1, p.getTipoDocumento());
        ps.setString(2, p.getNumDocumento());
        ps.setString(3, p.getPrimerNombre());
        ps.setString(4, p.getSegundoNombre());                 // setString con null deja la columna vacía
        ps.setString(5, p.getPrimerApellido());
        ps.setString(6, p.getSegundoApellido());
        ps.setObject(7, p.getFechaNacimiento(), Types.DATE);   // con el tipo, un null también entra bien
        ps.setString(8, p.getSexo());
        ps.setString(9, p.getEmail());
        ps.setString(10, p.getCalle());
        ps.setString(11, p.getBarrio());
        ps.setString(12, p.getCiudad());
    }

    public List<String> telefonos(int idPersona) throws SQLException {
        List<String> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_PERSONA_TELEFONOS)) {
            ps.setInt(1, idPersona);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(rs.getString("telefono"));
                }
            }
        }
        return lista;
    }

    /** Quita los teléfonos que tenía y guarda los del formulario. */
    public void reemplazarTelefonos(Connection con, int idPersona, List<String> telefonos) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PERSONA_BORRAR_TELEFONOS)) {
            ps.setInt(1, idPersona);
            ps.executeUpdate();
        }
        insertarTelefonos(con, idPersona, telefonos);
    }

    /** Guarda los teléfonos (atributo multivaluado) en un solo viaje a la base con addBatch. */
    public void insertarTelefonos(Connection con, int idPersona, List<String> telefonos) throws SQLException {
        if (telefonos == null || telefonos.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = Sql.preparar(con, SQL_PERSONA_INSERTAR_TELEFONO)) {
            for (String t : telefonos) {
                ps.setInt(1, idPersona);
                ps.setString(2, t);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public void actualizarBasicos(Connection con, int idPersona, DatosPersona p) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_PERSONA_ACTUALIZAR_BASICOS)) {
            ps.setString(1, p.getTipoDocumento());
            ps.setString(2, p.getNumDocumento());
            ps.setString(3, p.getPrimerNombre());
            ps.setString(4, p.getSegundoNombre());
            ps.setString(5, p.getPrimerApellido());
            ps.setString(6, p.getSegundoApellido());
            ps.setInt(7, idPersona);
            ps.executeUpdate();
        }
    }
}
