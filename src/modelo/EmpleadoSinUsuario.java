package modelo;

/**
 * Empleado (que no es médico) que todavía no tiene usuario.
 *
 * CORRECCIÓN ENTREGA 1 (observación 4): antes este record traía un Rol que "salía del tipo de empleado"
 * (subtipos RECEPCIONISTA y ADMINISTRADOR). Como esos subtipos se eliminaron del modelo, el empleado
 * ya no trae rol: el administrador lo elige al crear el usuario y se guarda en usuario.rol.
 */
public class EmpleadoSinUsuario {
    private final int idPersona;
    private final String nombre;
    private final String documento;

    public EmpleadoSinUsuario(int idPersona, String nombre, String documento) {
        this.idPersona = idPersona;
        this.nombre = nombre;
        this.documento = documento;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDocumento() {
        return documento;
    }

    @Override
    public String toString() {
        return nombre + " · " + documento;      // así se ve en el JComboBox
    }
}
