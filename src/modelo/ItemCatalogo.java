package modelo;

/** Una fila de cualquier catálogo; detalle es el dato extra (precio, NIT, descripción). */
public class ItemCatalogo {
    private final int id;
    private final String nombre;
    private final String detalle;
    private final boolean activo;

    public ItemCatalogo(int id, String nombre, String detalle, boolean activo) {
        this.id = id;
        this.nombre = nombre;
        this.detalle = detalle;
        this.activo = activo;
    }

    public int getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getDetalle() {
        return detalle;
    }

    public boolean isActivo() {
        return activo;
    }

    @Override
    public String toString() {
        return nombre;                          // así se ve en un JComboBox
    }
}
