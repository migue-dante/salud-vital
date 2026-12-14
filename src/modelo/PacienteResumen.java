package modelo;

/**
 * Un paciente en las listas y búsquedas.
 * CORRECCIÓN ENTREGA 1 (observación 3): categoria pasó de String a SubtipoPaciente
 * (subtipo de la especialización de PACIENTE, ya no una entidad TIPO_PACIENTE aparte).
 */
public record PacienteResumen(int idPersona, String documento, String nombreCompleto, SubtipoPaciente categoria) { }
