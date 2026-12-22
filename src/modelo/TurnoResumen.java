package modelo;

import java.time.LocalTime;

/** Un turno en la lista del día. estado: "en espera", "atendido" o "cancelado". */
public class TurnoResumen {
    private final int idTurno;
    private final int numTurno;
    private final String paciente;
    private final String medico;
    private final String tipoConsulta;
    private final LocalTime horaAsignacion;
    private final String estado;

    public TurnoResumen(int idTurno, int numTurno, String paciente, String medico, String tipoConsulta, LocalTime horaAsignacion, String estado) {
        this.idTurno = idTurno;
        this.numTurno = numTurno;
        this.paciente = paciente;
        this.medico = medico;
        this.tipoConsulta = tipoConsulta;
        this.horaAsignacion = horaAsignacion;
        this.estado = estado;
    }

    public int getIdTurno() {
        return idTurno;
    }

    public int getNumTurno() {
        return numTurno;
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

    public LocalTime getHoraAsignacion() {
        return horaAsignacion;
    }

    public String getEstado() {
        return estado;
    }
}
