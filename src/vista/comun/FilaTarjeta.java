package vista.comun;

/**
 * Una fila de lista tipo tarjeta (TablaHelper.comoTarjetas): título en negrita, detalle gris debajo
 * y, a la derecha, un valor destacado (por ejemplo un precio) o un chip de estado. Lo que sea null no se muestra.
 */
public record FilaTarjeta(String titulo, String detalle, String valor, String chip) {

    @Override
    public String toString() {
        return titulo;
    }
}
