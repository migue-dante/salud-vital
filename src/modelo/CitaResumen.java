package modelo;

import java.time.LocalTime;

/** Una cita en la lista del día. */
public class CitaResumen {
    private final int idCita;
    private final LocalTime hora;
    private final String paciente;
    private final String medico;
    private final String tipoConsulta;
    private final EstadoCita estado;

    public CitaResumen(int idCita, LocalTime hora, String paciente, String medico, String tipoConsulta, EstadoCita estado) {
        this.idCita = idCita;
        this.hora = hora;
        this.paciente = paciente;
        this.medico = medico;
        this.tipoConsulta = tipoConsulta;
        this.estado = estado;
    }

    public int getIdCita() {
        return idCita;
    }

    public LocalTime getHora() {
        return hora;
    }

    public String getPaciente() {
        return paciente;
    }

    public String getMedico() {
        return medico;
    }

    public String getTipoConsulta() {
        return tipoConsulta;
    }

    public EstadoCita getEstado() {
        return estado;
    }
}
