package modelo;

/** Los catálogos que administra el perfil administrador. */
public enum Catalogo {
    ESPECIALIDAD("Especialidades"),
    ASEGURADORA("Aseguradoras"),
    EMPRESA("Empresas"),
    TIPO_CONSULTA("Tipos de consulta"),
    SERVICIO_ADICIONAL("Servicios adicionales");

    private final String titulo;

    Catalogo(String titulo) { this.titulo = titulo; }

    public String titulo() { return titulo; }
}
