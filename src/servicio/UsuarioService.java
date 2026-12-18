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

/** Contrato 3: login y administración de usuarios (HU-01, HU-17). */
public class UsuarioService {
    /** true mientras Kevin no entregue las consultas de usuarios. Usuarios de prueba: recepcion, admin, director; clave 1234. */
    private static final boolean DATOS_DE_MENTIRA = true;

    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    /** Lo usa la ventana de login para mostrar los usuarios de prueba solo mientras no hay base de datos. */
    public static boolean usaDatosDePrueba() {
        return DATOS_DE_MENTIRA;
    }

    /** Devuelve el usuario si el nombre y la clave son correctos y está activo; si no, null. */
    public UsuarioLogin login(String usuario, char[] clave) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return loginDePrueba(usuario, clave);
        }
        UsuarioLogin u = usuarioDAO.buscarParaLogin(usuario);
        if (u != null && u.isActivo() && PasswordUtil.verificar(clave, u.getHash())) {
            return u;
        }
        return null;                           // mismo resultado si falla el usuario o la clave (HU-01)
    }

    public List<UsuarioResumen> listar() throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return usuarioDAO.listar();
        }
        return List.of(
                new UsuarioResumen(1, "recepcion", "Marta Lucía Gómez Arango", Rol.RECEPCIONISTA, true),
                new UsuarioResumen(2, "admin", "Julián Andrés Castaño Ruiz", Rol.ADMINISTRADOR, true),
                new UsuarioResumen(3, "director", "Beatriz Elena Salazar Mejía", Rol.DIRECTOR, true),
                new UsuarioResumen(4, "olenis", "Óscar David Lenis Torres", Rol.RECEPCIONISTA, false));
    }

    /**
     * Empleados sin usuario. Los médicos no tienen usuario (HU-17 caso 1).
     * CORRECCIÓN ENTREGA 1 (obs. 4): antes eran "recepcionistas y administradores sin usuario" y cada uno
     * traía su rol según su subtipo de empleado. Ahora son empleados que no son médicos, sin rol: el rol
     * se elige al crear el usuario.
     */
    public List<EmpleadoSinUsuario> empleadosSinUsuario() throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return usuarioDAO.empleadosSinUsuario();
        }
        return List.of(                        // DATOS DE MENTIRA
                new EmpleadoSinUsuario(110, "Natalia Ospina Restrepo", "CC 1116254789"),
                new EmpleadoSinUsuario(111, "Felipe Arango Díaz", "CC 94387112"));
    }

    public int crear(UsuarioNuevo u) throws SQLException {
        // CORRECCIÓN ENTREGA 1 (obs. 4): el rol ya no se deduce del tipo de empleado, así que se exige
        // que venga elegido. Cada usuario tiene exactamente un rol (HU-17 caso 1).
        if (u.getRol() == null) {
            throw new IllegalArgumentException("Elija el rol del usuario.");
        }
        if (DATOS_DE_MENTIRA) {
            for (UsuarioResumen x : listar()) {
                if (x.getNombreUsuario().equalsIgnoreCase(u.getNombreUsuario())) {
                    throw new IllegalArgumentException("Ese nombre de usuario ya está en uso.");   // HU-17 caso 2
                }
            }
        }
        if (DATOS_DE_MENTIRA) {
            return 99;
        }
        // La clave se convierte en hash aquí y nunca llega a la base. uq_usuario_nombre rechaza un nombre
        // repetido (HU-17 caso 2) y util.MensajesBD lo traduce. CORRECCIÓN ENTREGA 1 (obs. 4): se guarda el rol.
        return usuarioDAO.insertar(u.getIdPersona(), u.getNombreUsuario().trim(), PasswordUtil.hash(u.getClave()), u.getRol());
    }

    public void cambiarActivo(int idUsuario, boolean activo) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            usuarioDAO.cambiarActivo(idUsuario, activo);
        }
    }

    private UsuarioLogin loginDePrueba(String usuario, char[] clave) {
        if (!"1234".equals(new String(clave))) {
            return null;
        }
        if (usuario.equals("recepcion")) {
            return new UsuarioLogin(1, 101, "recepcion", "", true, Rol.RECEPCIONISTA);
        } else if (usuario.equals("admin")) {
            return new UsuarioLogin(2, 102, "admin", "", true, Rol.ADMINISTRADOR);
        } else if (usuario.equals("director")) {
            return new UsuarioLogin(3, 103, "director", "", true, Rol.DIRECTOR);
        }
        return null;
    }
}
