package modelo;

import seguridad.Rol;

/** Recepcionista o administrador que todavía no tiene usuario. El rol sale de su tipo de empleado. */
public record EmpleadoSinUsuario(int idPersona, String nombre, String documento, Rol rol) {

    @Override
    public String toString() {
        return nombre + " · " + documento;      // así se ve en el JComboBox
    }
}
