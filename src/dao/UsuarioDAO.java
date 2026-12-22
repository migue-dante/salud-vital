package dao;

import config.ConexionBD;
import modelo.EmpleadoSinUsuario;
import modelo.UsuarioLogin;
import modelo.UsuarioResumen;
import seguridad.Rol;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Acceso a la tabla usuario. El SQL está en bd/03_consultas.sql (mismo ID que la constante). */
public class UsuarioDAO {

    // Ficha -> ID: SQL_USUARIO_LOGIN | Parámetros: 1) nombre de usuario (String)
    //          Devuelve: id_usuario, id_persona, contrasena_hash, activo,
    //                    rol ('recepcionista', 'administrador' o 'director')
    //          CORRECCIÓN ENTREGA 1 (obs. 4): "rol" es una columna de la tabla usuario (con CHECK).
    //          Antes se deducía del subtipo de empleado (tablas recepcionista y administrador, más
    //          administrador.cargo para el director); esas tablas se eliminaron porque son roles, no entidades.
    private static final String SQL_USUARIO_LOGIN = """
            SELECT u.id_usuario,
                   u.id_persona,
                   u.contrasena_hash,
                   u.activo AND e.activo AS activo,
                   u.rol
            FROM usuario u
            JOIN empleado e ON e.id_persona = u.id_persona
            WHERE u.nombre_usuario = ?
            """;

    // Ficha -> ID: SQL_USUARIO_LISTAR | Parámetros: ninguno
    //          Devuelve: id_usuario, nombre_usuario, empleado (nombre completo de la persona), rol, activo
    //          (ordenados por nombre_usuario)
    private static final String SQL_USUARIO_LISTAR = """
            SELECT u.id_usuario,
                   u.nombre_usuario,
                   CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS empleado,
                   u.rol,
                   u.activo
            FROM usuario u
            JOIN persona p ON p.id_persona = u.id_persona
            ORDER BY u.nombre_usuario
            """;

    // Ficha -> ID: SQL_USUARIO_EMPLEADOS_SIN_USUARIO | Parámetros: ninguno
    //          Devuelve: id_persona, nombre_completo, tipo_documento, num_documento
    //          Qué trae: empleados activos que no son médicos y todavía no tienen usuario (HU-17 caso 1).
    private static final String SQL_USUARIO_EMPLEADOS_SIN_USUARIO = """
            SELECT e.id_persona,
                   CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS nombre_completo,
                   p.tipo_documento,
                   p.num_documento
            FROM empleado e
            JOIN persona p ON p.id_persona = e.id_persona
            WHERE e.activo
              AND NOT EXISTS (SELECT 1 FROM medico m WHERE m.id_persona = e.id_persona)
              AND NOT EXISTS (SELECT 1 FROM usuario u WHERE u.id_persona = e.id_persona)
            ORDER BY p.primer_nombre, p.primer_apellido
            """;

    // Ficha -> ID: SQL_USUARIO_INSERTAR | Parámetros: 1) id_persona del empleado (int) 2) nombre_usuario
    //          3) contrasena_hash (el texto que da PasswordUtil.hash) 4) rol ('recepcionista', 'administrador'
    //          o 'director'). Hace: crea el usuario activo. El id_usuario generado lo pide Java.
    //          CORRECCIÓN ENTREGA 1 (obs. 4): el rol lo elige el administrador y se guarda en usuario.rol.
    private static final String SQL_USUARIO_INSERTAR = """
            INSERT INTO usuario (id_persona, nombre_usuario, contrasena_hash, rol, activo)
            VALUES (?, ?, ?, ?, TRUE)
            """;

    // Ficha -> ID: SQL_USUARIO_CAMBIAR_ACTIVO | Parámetros: 1) activo (boolean) 2) id_usuario (int)
    //          Devuelve: filas afectadas
    private static final String SQL_USUARIO_CAMBIAR_ACTIVO = """
            UPDATE usuario
            SET activo = ?
            WHERE id_usuario = ?
            """;

    /** Devuelve el usuario con ese nombre, o null si no existe. */
    public UsuarioLogin buscarParaLogin(String nombreUsuario) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_USUARIO_LOGIN)) {
            ps.setString(1, nombreUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new UsuarioLogin(
                        rs.getInt("id_usuario"),
                        rs.getInt("id_persona"),
                        nombreUsuario,
                        rs.getString("contrasena_hash"),
                        rs.getBoolean("activo"),
                        Rol.desdeBD(rs.getString("rol")));    // CORRECCIÓN ENTREGA 1 (obs. 4)
            }
        }
    }

    public List<UsuarioResumen> listar() throws SQLException {
        List<UsuarioResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_USUARIO_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new UsuarioResumen(
                        rs.getInt("id_usuario"),
                        rs.getString("nombre_usuario"),
                        rs.getString("empleado"),
                        Rol.desdeBD(rs.getString("rol")),
                        rs.getBoolean("activo")));
            }
        }
        return lista;
    }

    public List<EmpleadoSinUsuario> empleadosSinUsuario() throws SQLException {
        List<EmpleadoSinUsuario> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_USUARIO_EMPLEADOS_SIN_USUARIO);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new EmpleadoSinUsuario(
                        rs.getInt("id_persona"),
                        rs.getString("nombre_completo"),
                        rs.getString("tipo_documento") + " " + rs.getString("num_documento")));
            }
        }
        return lista;
    }

    /** Crea el usuario y devuelve su id. El hash ya viene calculado: la clave nunca llega a la base. */
    public int insertar(int idPersona, String nombreUsuario, String hash, Rol rol) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_USUARIO_INSERTAR, new String[]{"id_usuario"})) {
            ps.setInt(1, idPersona);
            ps.setString(2, nombreUsuario);
            ps.setString(3, hash);
            ps.setString(4, rol.getValorBD());                   // CORRECCIÓN ENTREGA 1 (obs. 4)
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    public int cambiarActivo(int idUsuario, boolean activo) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_USUARIO_CAMBIAR_ACTIVO)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, idUsuario);
            return ps.executeUpdate();
        }
    }
}
