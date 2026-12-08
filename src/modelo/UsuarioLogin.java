package modelo;

import seguridad.Rol;

/** Datos que el login necesita de un usuario. */
public record UsuarioLogin(int idUsuario, int idPersona, String nombreUsuario,
                           String hash, boolean activo, Rol rol) { }
