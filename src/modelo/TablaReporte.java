package modelo;

import java.util.List;

/** Resultado de un reporte: nombres de columnas y filas listas para una JTable. */
public record TablaReporte(List<String> columnas, List<Object[]> filas) { }
