package modelo;

import seguridad.Rol;

/** Datos para crear un usuario a un empleado existente. */
public record UsuarioNuevo(int idPersona, String nombreUsuario, char[] clave, Rol rol) { }
