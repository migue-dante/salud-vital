package modelo;

/** Una fila de cualquier catálogo; detalle es el dato extra (precio, NIT, descripción). */
public record ItemCatalogo(int id, String nombre, String detalle, boolean activo) { }
