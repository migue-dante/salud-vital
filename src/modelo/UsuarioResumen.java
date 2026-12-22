package modelo;

import seguridad.Rol;

/** Un usuario en la lista de administración (HU-17). */
public class UsuarioResumen {
    private final int idUsuario;
    private final String nombreUsuario;
    private final String empleado;
    private final Rol rol;
    private final boolean activo;

    public UsuarioResumen(int idUsuario, String nombreUsuario, String empleado, Rol rol, boolean activo) {
        this.idUsuario = idUsuario;
        this.nombreUsuario = nombreUsuario;
        this.empleado = empleado;
        this.rol = rol;
        this.activo = activo;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getEmpleado() {
        return empleado;
    }

    public Rol getRol() {
        return rol;
    }

    public boolean isActivo() {
        return activo;
    }
}
