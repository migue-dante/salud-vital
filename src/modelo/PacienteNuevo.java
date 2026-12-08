package modelo;

import java.time.LocalDate;
import java.util.List;

/**
 * Datos del formulario de registro de paciente.
 * Según la categoría: afiliado usa idAseguradora, numAfiliacion y fechaAfiliacion;
 * convenio usa idConvenio; particular no usa ninguno de esos (van en null).
 */
public record PacienteNuevo(String tipoDocumento, String numDocumento,
                            String primerNombre, String segundoNombre,
                            String primerApellido, String segundoApellido,
                            LocalDate fechaNacimiento, String sexo, String email,
                            String calle, String barrio, String ciudad,
                            List<String> telefonos, String categoria,
                            Integer idAseguradora, String numAfiliacion, LocalDate fechaAfiliacion,
                            Integer idConvenio, Integer idCodeudor) { }
