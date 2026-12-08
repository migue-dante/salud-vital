package seguridad;

/** Guarda quién inició sesión mientras la aplicación está abierta. */
public final class Sesion {
    private static Integer idUsuario;
    private static Integer idEmpleado;      // id_persona del empleado (se usa como id_recepcionista en cita)
    private static String nombreUsuario;
    private static Rol rol;

    private Sesion() { }

    public static void iniciar(int idUsu, int idEmp, String nombre, Rol r) {
        idUsuario = idUsu;
        idEmpleado = idEmp;
        nombreUsuario = nombre;
        rol = r;
    }

    public static void cerrar() {
        idUsuario = null;
        idEmpleado = null;
        nombreUsuario = null;
        rol = null;
    }

    public static boolean activa() { return rol != null; }
    public static Rol getRol() { return rol; }
    public static Integer getIdUsuario() { return idUsuario; }
    public static Integer getIdEmpleado() { return idEmpleado; }
    public static String getNombreUsuario() { return nombreUsuario; }
}
