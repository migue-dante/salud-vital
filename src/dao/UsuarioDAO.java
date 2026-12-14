package dao;

import config.ConexionBD;
import modelo.UsuarioLogin;
import seguridad.Rol;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** Acceso a la tabla usuario. El SQL lo entrega Kevin (catálogo de consultas). */
public class UsuarioDAO {

    // Ficha -> ID: SQL_USUARIO_LOGIN | Parámetros: 1) nombre de usuario (String)
    //          Devuelve: id_usuario, id_persona, contrasena_hash, activo,
    //                    rol ('recepcionista', 'administrador' o 'director')
    //          CORRECCIÓN ENTREGA 1 (obs. 4): "rol" es una columna de la tabla usuario (con CHECK).
    //          Antes se deducía del subtipo de empleado (tablas recepcionista y administrador, más
    //          administrador.cargo para el director); esas tablas se eliminaron porque son roles, no entidades.
    private static final String SQL_USUARIO_LOGIN = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    public Optional<UsuarioLogin> buscarParaLogin(String nombreUsuario) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = con.prepareStatement(SQL_USUARIO_LOGIN)) {
            ps.setString(1, nombreUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new UsuarioLogin(
                        rs.getInt("id_usuario"),
                        rs.getInt("id_persona"),
                        nombreUsuario,
                        rs.getString("contrasena_hash"),
                        rs.getBoolean("activo"),
                        Rol.desdeBD(rs.getString("rol"))));   // CORRECCIÓN ENTREGA 1 (obs. 4)
            }
        }
    }
}
