package modelo;

import java.time.LocalTime;

/** Una cita en la lista del día. */
public record CitaResumen(int idCita, LocalTime hora, String paciente, String medico,
                          String tipoConsulta, EstadoCita estado) { }
