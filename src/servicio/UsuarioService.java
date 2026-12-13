package servicio;

import dao.UsuarioDAO;
import modelo.EmpleadoSinUsuario;
import modelo.UsuarioLogin;
import modelo.UsuarioNuevo;
import modelo.UsuarioResumen;
import seguridad.PasswordUtil;
import seguridad.Rol;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Contrato 3: login y administración de usuarios (HU-01, HU-17). */
public class UsuarioService {
    /** true mientras Kevin no entregue SQL_USUARIO_LOGIN. Usuarios de prueba: recepcion, admin, director; clave 1234. */
    private static final boolean DATOS_DE_MENTIRA = true;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    /** Lo usa la ventana de login para mostrar los usuarios de prueba solo mientras no hay base de datos. */
    public static boolean usaDatosDePrueba() {
        return DATOS_DE_MENTIRA;
    }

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

    public List<UsuarioResumen> listar() throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por una consulta de Kevin.
        return List.of(
                new UsuarioResumen(1, "recepcion", "Marta Lucía Gómez Arango", Rol.RECEPCIONISTA, true),
                new UsuarioResumen(2, "admin", "Julián Andrés Castaño Ruiz", Rol.ADMINISTRADOR, true),
                new UsuarioResumen(3, "director", "Beatriz Elena Salazar Mejía", Rol.DIRECTOR, true),
                new UsuarioResumen(4, "olenis", "Óscar David Lenis Torres", Rol.RECEPCIONISTA, false));
    }

    /** Recepcionistas y administradores sin usuario. Los médicos no tienen usuario (HU-17 caso 1). */
    public List<EmpleadoSinUsuario> empleadosSinUsuario() throws SQLException {
        return List.of(                        // DATOS DE MENTIRA
                new EmpleadoSinUsuario(110, "Natalia Ospina Restrepo", "CC 1116254789", Rol.RECEPCIONISTA),
                new EmpleadoSinUsuario(111, "Felipe Arango Díaz", "CC 94387112", Rol.DIRECTOR));
    }

    public int crear(UsuarioNuevo u) throws SQLException {
        if (DATOS_DE_MENTIRA && listar().stream().anyMatch(x -> x.nombreUsuario().equalsIgnoreCase(u.nombreUsuario()))) {
            throw new IllegalArgumentException("Ese nombre de usuario ya está en uso.");   // HU-17 caso 2
        }
        // TODO real: hash con PasswordUtil.hash(u.clave()) y SQL_USUARIO_INSERTAR de Kevin.
        return 99;
    }

    public void cambiarActivo(int idUsuario, boolean activo) throws SQLException {
        // TODO real: SQL_USUARIO_DESACTIVAR de Kevin (y su par para activar).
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
