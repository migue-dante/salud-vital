package modelo;

/** Los catálogos que administra el perfil administrador. */
public enum Catalogo {
    ESPECIALIDAD("Especialidades", "Descripción"),
    ASEGURADORA("Aseguradoras", "NIT"),
    EMPRESA("Empresas", "NIT"),
    TIPO_CONSULTA("Tipos de consulta", "Costo base"),
    SERVICIO_ADICIONAL("Servicios adicionales", "Precio");

    private final String titulo;
    private final String detalle;     // qué significa la columna "detalle" en este catálogo

    Catalogo(String titulo, String detalle) {
        this.titulo = titulo;
        this.detalle = detalle;
    }

    public String getTitulo() { return titulo; }

    public String getDetalle() { return detalle; }

    /** true si el detalle es dinero (se valida como valor mayor o igual a 0). */
    public boolean detalleEsDinero() {
        return this == TIPO_CONSULTA || this == SERVICIO_ADICIONAL;
    }
}
