package modelo;

import java.time.LocalDate;
import java.util.List;

/**
 * Datos del formulario de registro de paciente.
 * Según el subtipo: afiliado usa idAseguradora, numAfiliacion y fechaAfiliacion;
 * convenio usa idConvenio; particular no usa ninguno de esos (van en null).
 *
 * CORRECCIÓN ENTREGA 1 (observación 3): el campo categoria pasó de String a SubtipoPaciente,
 * porque el tipo de paciente ya no es una entidad (TIPO_PACIENTE) sino el discriminador de la
 * especialización PACIENTE -> AFILIADO / PARTICULAR / CONVENIO.
 */
public record PacienteNuevo(String tipoDocumento, String numDocumento,
                            String primerNombre, String segundoNombre,
                            String primerApellido, String segundoApellido,
                            LocalDate fechaNacimiento, String sexo, String email,
                            String calle, String barrio, String ciudad,
                            List<String> telefonos, SubtipoPaciente categoria,
                            Integer idAseguradora, String numAfiliacion, LocalDate fechaAfiliacion,
                            Integer idConvenio, Integer idCodeudor) { }
