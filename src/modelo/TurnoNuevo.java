package modelo;

/**
 * Datos para asignar un turno a un paciente sin cita.
 *
 * CORRECCIÓN ENTREGA 1 (observación 5): "Está representando como relaciones algunas actividades
 * operativas que no son funciones del sistema. Por ejemplo: asigna turno".
 * Antes el MER tenía las relaciones ASIGNA_TURNO y SOLICITA_TURNO, que describen acciones de
 * personas. Ahora el turno solo guarda los datos que lo definen: el paciente al que pertenece
 * (TURNO "es_de" PACIENTE), el médico que lo atiende (TURNO "atendido_por" MEDICO) y el tipo de
 * consulta (TURNO "es_de_tipo" TIPO_CONSULTA). No se guarda quién lo asignó.
 */
public class TurnoNuevo {
    private final int idPaciente;
    private final int idMedico;
    private final int idTipoConsulta;

    public TurnoNuevo(int idPaciente, int idMedico, int idTipoConsulta) {
        this.idPaciente = idPaciente;
        this.idMedico = idMedico;
        this.idTipoConsulta = idTipoConsulta;
    }

    public int getIdPaciente() {
        return idPaciente;
    }

    public int getIdMedico() {
        return idMedico;
    }

    public int getIdTipoConsulta() {
        return idTipoConsulta;
    }
}
