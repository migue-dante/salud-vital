package modelo;

import java.time.LocalDate;
import java.time.LocalTime;

/** Datos para agendar una cita. */
public record CitaNueva(int idPaciente, int idMedico, int idTipoConsulta, LocalDate fecha, LocalTime hora) { }
