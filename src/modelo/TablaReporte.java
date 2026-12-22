package modelo;

import java.util.List;

/** Resultado de un reporte: nombres de columnas y filas listas para una JTable. */
public class TablaReporte {
    private final List<String> columnas;
    private final List<Object[]> filas;

    public TablaReporte(List<String> columnas, List<Object[]> filas) {
        this.columnas = columnas;
        this.filas = filas;
    }

    public List<String> getColumnas() {
        return columnas;
    }

    public List<Object[]> getFilas() {
        return filas;
    }
}
