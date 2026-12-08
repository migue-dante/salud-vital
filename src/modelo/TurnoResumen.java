package modelo;

/** Un turno en la lista de espera. */
public record TurnoResumen(int idTurno, int numTurno, String paciente, String medico, String estado) { }
