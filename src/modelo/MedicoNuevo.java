package modelo;

import java.util.List;

/**
 * Datos del formulario de médico (la persona y el empleado se crean en la misma transacción).
 * idPersona = 0 cuando es nuevo. idSupervisor = null si no tiene supervisor.
 */
public class MedicoNuevo {
    private final int idPersona;
    private final String tipoDocumento;
    private final String numDocumento;
    private final String nombres;
    private final String apellidos;
    private final String registroMedico;
    private final int aniosExperiencia;
    private final List<Integer> idEspecialidades;
    private final Integer idSupervisor;
    private final List<HorarioMedico> horarios;

    public MedicoNuevo(int idPersona, String tipoDocumento, String numDocumento, String nombres, String apellidos, String registroMedico, int aniosExperiencia, List<Integer> idEspecialidades, Integer idSupervisor, List<HorarioMedico> horarios) {
        this.idPersona = idPersona;
        this.tipoDocumento = tipoDocumento;
        this.numDocumento = numDocumento;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.registroMedico = registroMedico;
        this.aniosExperiencia = aniosExperiencia;
        this.idEspecialidades = idEspecialidades;
        this.idSupervisor = idSupervisor;
        this.horarios = horarios;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumDocumento() {
        return numDocumento;
    }

    public String getNombres() {
        return nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getRegistroMedico() {
        return registroMedico;
    }

    public int getAniosExperiencia() {
        return aniosExperiencia;
    }

    public List<Integer> getIdEspecialidades() {
        return idEspecialidades;
    }

    public Integer getIdSupervisor() {
        return idSupervisor;
    }

    public List<HorarioMedico> getHorarios() {
        return horarios;
    }
}
