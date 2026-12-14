package modelo;

import seguridad.Rol;

/**
 * Datos para crear un usuario a un empleado existente.
 * CORRECCIÓN ENTREGA 1 (obs. 4): el rol lo elige el administrador y se guarda en usuario.rol
 * (antes salía del subtipo RECEPCIONISTA o ADMINISTRADOR del empleado, que ya no existen).
 */
public record UsuarioNuevo(int idPersona, String nombreUsuario, char[] clave, Rol rol) { }
