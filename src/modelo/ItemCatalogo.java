package modelo;

/** Una fila de cualquier catálogo; detalle es el dato extra (precio, NIT, descripción). */
public record ItemCatalogo(int id, String nombre, String detalle, boolean activo) {

    @Override
    public String toString() {
        return nombre;                          // así se ve en un JComboBox
    }
}
