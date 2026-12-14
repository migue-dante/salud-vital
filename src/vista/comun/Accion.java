package vista.comun;

/** Un botón pequeño dentro de una fila de tabla (TablaHelper.columnaAcciones). */
public record Accion(String texto, Boton.Tipo tipo, Runnable alHacer) {

    public static Accion primaria(String texto, Runnable alHacer) {
        return new Accion(texto, Boton.Tipo.PRIMARIO, alHacer);
    }

    public static Accion secundaria(String texto, Runnable alHacer) {
        return new Accion(texto, Boton.Tipo.SECUNDARIO, alHacer);
    }
}
