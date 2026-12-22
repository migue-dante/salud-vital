package modelo;

import seguridad.Rol;

/** Datos que el login necesita de un usuario (parte del modelo en MVC). */
public class UsuarioLogin {
    private final int idUsuario;
    private final int idPersona;
    private final String nombreUsuario;
    private final String hash;
    private final boolean activo;
    private final Rol rol;

    public UsuarioLogin(int idUsuario, int idPersona, String nombreUsuario, String hash, boolean activo, Rol rol) {
        this.idUsuario = idUsuario;
        this.idPersona = idPersona;
        this.nombreUsuario = nombreUsuario;
        this.hash = hash;
        this.activo = activo;
        this.rol = rol;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getHash() {
        return hash;
    }

    public boolean isActivo() {
        return activo;
    }

    public Rol getRol() {
        return rol;
    }
}
