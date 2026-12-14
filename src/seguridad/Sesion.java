package seguridad;

/** Guarda quién inició sesión mientras la aplicación está abierta. */
public final class Sesion {
    private static Integer idUsuario;
    // CORRECCIÓN ENTREGA 1 (observaciones 4 y 5): antes se llamaba idEmpleado y se usaba como
    // id_recepcionista al guardar una cita (relación REGISTRA RECEPCIONISTA–CITA). Como recepcionista
    // ya no es entidad y "quién agendó" es una actividad operativa, la cita no guarda a la recepcionista.
    // Ahora solo es el id_persona del empleado dueño del usuario, por si alguna pantalla lo necesita.
    private static Integer idPersona;
    private static String nombreUsuario;
    private static Rol rol;

    private Sesion() { }

    public static void iniciar(int idUsu, int idPer, String nombre, Rol r) {
        idUsuario = idUsu;
        idPersona = idPer;
        nombreUsuario = nombre;
        rol = r;
    }

    public static void cerrar() {
        idUsuario = null;
        idPersona = null;
        nombreUsuario = null;
        rol = null;
    }

    public static boolean activa() { return rol != null; }
    public static Rol getRol() { return rol; }
    public static Integer getIdUsuario() { return idUsuario; }
    public static Integer getIdPersona() { return idPersona; }   // CORRECCIÓN ENTREGA 1: antes getIdEmpleado()
    public static String getNombreUsuario() { return nombreUsuario; }
}
