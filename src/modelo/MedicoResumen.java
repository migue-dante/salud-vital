package modelo;

/** Un médico en las listas. */
public record MedicoResumen(int idPersona, String nombreCompleto, String registroMedico,
                            String especialidades, boolean activo) { }
