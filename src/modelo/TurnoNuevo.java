package modelo;

/** Datos para asignar un turno a un paciente sin cita. */
public record TurnoNuevo(int idPaciente, int idMedico, int idTipoConsulta) { }
