package modelo;

import java.util.List;

/**
 * Datos del formulario de médico (la persona y el empleado se crean en la misma transacción).
 * idPersona = 0 cuando es nuevo. idSupervisor = null si no tiene supervisor.
 */
public record MedicoNuevo(int idPersona, String tipoDocumento, String numDocumento, String nombres, String apellidos,
                          String registroMedico, int aniosExperiencia,
                          List<Integer> idEspecialidades, Integer idSupervisor,
                          List<HorarioMedico> horarios) { }
