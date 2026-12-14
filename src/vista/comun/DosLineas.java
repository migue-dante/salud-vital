package vista.comun;

/**
 * Valor de una celda de tabla en dos líneas: texto principal y un detalle gris debajo
 * (por ejemplo, el paciente y su tipo de consulta). Lo dibuja TablaHelper.columnaDosLineas.
 */
public record DosLineas(String titulo, String detalle) {

    @Override
    public String toString() {
        return titulo;                 // así ordena la tabla por el texto principal
    }
}
