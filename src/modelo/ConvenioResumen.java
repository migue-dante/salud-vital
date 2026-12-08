package modelo;

import java.time.LocalDate;

/** Un convenio en las listas. */
public record ConvenioResumen(int idConvenio, String nombre, String empresa,
                              LocalDate fechaInicio, LocalDate fechaFin, boolean activo) { }
