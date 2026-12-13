package modelo;

import seguridad.Rol;

/** Un usuario en la lista de administración (HU-17). */
public record UsuarioResumen(int idUsuario, String nombreUsuario, String empleado, Rol rol, boolean activo) { }
