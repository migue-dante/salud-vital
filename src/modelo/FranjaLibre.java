package modelo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Una hora libre de un médico para agendar. */
public class FranjaLibre {
    private final int idMedico;
    private final String medico;
    private final LocalDate fecha;
    private final LocalTime hora;

    public FranjaLibre(int idMedico, String medico, LocalDate fecha, LocalTime hora) {
        this.idMedico = idMedico;
        this.medico = medico;
        this.fecha = fecha;
        this.hora = hora;
    }

    public int getIdMedico() {
        return idMedico;
    }

    public String getMedico() {
        return medico;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHora() {
        return hora;
    }
}
