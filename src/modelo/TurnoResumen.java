package modelo;

import java.time.LocalTime;

/** Un turno en la lista del día. estado: "en espera", "atendido" o "cancelado". */
public record TurnoResumen(int idTurno, int numTurno, String paciente, String medico,
                           String tipoConsulta, LocalTime horaAsignacion, String estado) { }
