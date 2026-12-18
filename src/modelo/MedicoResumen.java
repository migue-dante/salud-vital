package modelo;

/** Un médico en las listas. */
public class MedicoResumen {
    private final int idPersona;
    private final String nombreCompleto;
    private final String registroMedico;
    private final String especialidades;
    private final boolean activo;

    public MedicoResumen(int idPersona, String nombreCompleto, String registroMedico, String especialidades, boolean activo) {
        this.idPersona = idPersona;
        this.nombreCompleto = nombreCompleto;
        this.registroMedico = registroMedico;
        this.especialidades = especialidades;
        this.activo = activo;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getRegistroMedico() {
        return registroMedico;
    }

    public String getEspecialidades() {
        return especialidades;
    }

    public boolean isActivo() {
        return activo;
    }

    @Override
    public String toString() {
        return nombreCompleto;                  // así se ve en un JComboBox
    }
}
