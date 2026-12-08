package modelo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Una hora libre de un médico para agendar. */
public record FranjaLibre(int idMedico, String medico, LocalDate fecha, LocalTime hora) { }
