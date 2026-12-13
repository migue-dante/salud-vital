package modelo;

import java.time.LocalDate;

/** Datos del formulario de convenio. idConvenio = 0 cuando es nuevo. */
public record ConvenioNuevo(int idConvenio, int idEmpresa, String nombre, String beneficios,
                            LocalDate fechaInicio, LocalDate fechaFin) { }
