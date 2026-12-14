package modelo;

import java.time.LocalTime;

/**
 * Una atención abierta (sin factura), venga de una cita o de un turno.
 * CORRECCIÓN ENTREGA 1 (observación 3): categoria pasó de String a SubtipoPaciente.
 */
public record AtencionActiva(int idAtencion, int idPaciente, String paciente, SubtipoPaciente categoria,
                             int idTipoConsulta, String tipoConsulta, String medico,
                             LocalTime horaInicio, LocalTime horaFin, String origen) {

    @Override
    public String toString() {
        return util.Formato.hora(horaInicio) + " · " + paciente;   // así se ve en el JComboBox
    }
}
