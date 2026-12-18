package modelo;

/**
 * Un paciente en las listas y búsquedas.
 * CORRECCIÓN ENTREGA 1 (observación 3): categoria pasó de String a SubtipoPaciente
 * (subtipo de la especialización de PACIENTE, ya no una entidad TIPO_PACIENTE aparte).
 */
public class PacienteResumen {
    private final int idPersona;
    private final String documento;
    private final String nombreCompleto;
    private final SubtipoPaciente categoria;

    public PacienteResumen(int idPersona, String documento, String nombreCompleto, SubtipoPaciente categoria) {
        this.idPersona = idPersona;
        this.documento = documento;
        this.nombreCompleto = nombreCompleto;
        this.categoria = categoria;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public String getDocumento() {
        return documento;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public SubtipoPaciente getCategoria() {
        return categoria;
    }
}
