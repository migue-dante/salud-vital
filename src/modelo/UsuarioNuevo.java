package modelo;

import seguridad.Rol;

/**
 * Datos para crear un usuario a un empleado existente.
 * CORRECCIÓN ENTREGA 1 (obs. 4): el rol lo elige el administrador y se guarda en usuario.rol
 * (antes salía del subtipo RECEPCIONISTA o ADMINISTRADOR del empleado, que ya no existen).
 */
public class UsuarioNuevo {
    private final int idPersona;
    private final String nombreUsuario;
    private final char[] clave;
    private final Rol rol;

    public UsuarioNuevo(int idPersona, String nombreUsuario, char[] clave, Rol rol) {
        this.idPersona = idPersona;
        this.nombreUsuario = nombreUsuario;
        this.clave = clave;
        this.rol = rol;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public char[] getClave() {
        return clave;
    }

    public Rol getRol() {
        return rol;
    }
}
