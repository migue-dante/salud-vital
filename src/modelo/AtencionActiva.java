package modelo;

import java.time.LocalTime;

/**
 * Una atención abierta (sin factura), venga de una cita o de un turno.
 * CORRECCIÓN ENTREGA 1 (observación 3): categoria pasó de String a SubtipoPaciente.
 */
public class AtencionActiva {
    private final int idAtencion;
    private final int idPaciente;
    private final String paciente;
    private final SubtipoPaciente categoria;
    private final int idTipoConsulta;
    private final String tipoConsulta;
    private final String medico;
    private final LocalTime horaInicio;
    private final LocalTime horaFin;
    private final String origen;

    public AtencionActiva(int idAtencion, int idPaciente, String paciente, SubtipoPaciente categoria, int idTipoConsulta, String tipoConsulta, String medico, LocalTime horaInicio, LocalTime horaFin, String origen) {
        this.idAtencion = idAtencion;
        this.idPaciente = idPaciente;
        this.paciente = paciente;
        this.categoria = categoria;
        this.idTipoConsulta = idTipoConsulta;
        this.tipoConsulta = tipoConsulta;
        this.medico = medico;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.origen = origen;
    }

    public int getIdAtencion() {
        return idAtencion;
    }

    public int getIdPaciente() {
        return idPaciente;
    }

    public String getPaciente() {
        return paciente;
    }

    public SubtipoPaciente getCategoria() {
        return categoria;
    }

    public int getIdTipoConsulta() {
        return idTipoConsulta;
    }

    public String getTipoConsulta() {
        return tipoConsulta;
    }

    public String getMedico() {
        return medico;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public String getOrigen() {
        return origen;
    }

    @Override
    public String toString() {
        return util.Formato.hora(horaInicio) + " · " + paciente;   // así se ve en el JComboBox
    }
}
