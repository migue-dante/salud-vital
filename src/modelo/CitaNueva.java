package modelo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Datos para agendar una cita. */
public class CitaNueva {
    private final int idPaciente;
    private final int idMedico;
    private final int idTipoConsulta;
    private final LocalDate fecha;
    private final LocalTime hora;

    public CitaNueva(int idPaciente, int idMedico, int idTipoConsulta, LocalDate fecha, LocalTime hora) {
        this.idPaciente = idPaciente;
        this.idMedico = idMedico;
        this.idTipoConsulta = idTipoConsulta;
        this.fecha = fecha;
        this.hora = hora;
    }

    public int getIdPaciente() {
        return idPaciente;
    }

    public int getIdMedico() {
        return idMedico;
    }

    public int getIdTipoConsulta() {
        return idTipoConsulta;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHora() {
        return hora;
    }
}
