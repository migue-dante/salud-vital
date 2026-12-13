package modelo;

/** Un médico en las listas. */
public record MedicoResumen(int idPersona, String nombreCompleto, String registroMedico,
                            String especialidades, boolean activo) {

    @Override
    public String toString() {
        return nombreCompleto;                  // así se ve en un JComboBox
    }
}
