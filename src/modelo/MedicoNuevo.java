package modelo;

import java.util.List;

/** Datos del formulario de médico (la persona y el empleado se crean en la misma transacción). */
public record MedicoNuevo(String tipoDocumento, String numDocumento, String nombres, String apellidos,
                          String registroMedico, int aniosExperiencia,
                          List<Integer> idEspecialidades, Integer idSupervisor) { }
