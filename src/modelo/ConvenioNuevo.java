package modelo;

import java.time.LocalDate;

/** Datos del formulario de convenio. */
public record ConvenioNuevo(int idEmpresa, String nombre, String beneficios,
                            LocalDate fechaInicio, LocalDate fechaFin) { }
