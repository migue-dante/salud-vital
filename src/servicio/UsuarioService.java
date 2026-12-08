package servicio;

import dao.UsuarioDAO;
import modelo.UsuarioLogin;
import modelo.UsuarioNuevo;
import seguridad.PasswordUtil;
import seguridad.Rol;

import java.sql.SQLException;
import java.util.Optional;

/** Contrato 3: login y administración de usuarios. */
public class UsuarioService {
    /** true mientras Kevin no entregue SQL_USUARIO_LOGIN. Usuarios de prueba: recepcion, admin, director; clave 1234. */
    private static final boolean DATOS_DE_MENTIRA = true;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public Optional<UsuarioLogin> login(String usuario, char[] clave) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return loginDePrueba(usuario, clave);
        }
        Optional<UsuarioLogin> u = usuarioDAO.buscarParaLogin(usuario);
        if (u.isPresent() && u.get().activo() && PasswordUtil.verificar(clave, u.get().hash())) {
            return u;
        }
        return Optional.empty();               // mismo resultado si falla el usuario o la clave (HU-01)
    }

    public int crear(UsuarioNuevo u) throws SQLException {
        // TODO real: hash con PasswordUtil.hash(u.clave()) y SQL_USUARIO_INSERTAR de Kevin.
        return 99;
    }

    public void desactivar(int idUsuario) throws SQLException {
        // TODO real: SQL_USUARIO_DESACTIVAR de Kevin.
    }

    private Optional<UsuarioLogin> loginDePrueba(String usuario, char[] clave) {
        if (!"1234".equals(new String(clave))) {
            return Optional.empty();
        }
        return switch (usuario) {
            case "recepcion" -> Optional.of(new UsuarioLogin(1, 101, "recepcion", "", true, Rol.RECEPCIONISTA));
            case "admin" -> Optional.of(new UsuarioLogin(2, 102, "admin", "", true, Rol.ADMINISTRADOR));
            case "director" -> Optional.of(new UsuarioLogin(3, 103, "director", "", true, Rol.DIRECTOR));
            default -> Optional.empty();
        };
    }
}
