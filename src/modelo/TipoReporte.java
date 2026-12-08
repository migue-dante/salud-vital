package modelo;

/** Los reportes del perfil dirección. */
public enum TipoReporte {
    SERVICIOS_DISPONIBLES("HU-18 · Servicios y especialidades disponibles"),
    CITAS_PACIENTE("HU-19 · Citas de un paciente"),
    INGRESOS_MENSUALES("HU-20 · Ingresos mensuales por servicios adicionales"),
    OCUPACION_MEDICOS("HU-21 · Ocupación de los médicos"),
    SERVICIOS_MAS_SOLICITADOS("HU-22 · Servicios más solicitados"),
    TASA_CANCELACION("HU-23 · Tasa de cancelación"),
    DEUDAS_PENDIENTES("HU-24 · Deudas pendientes");

    private final String titulo;

    TipoReporte(String titulo) { this.titulo = titulo; }

    @Override
    public String toString() { return titulo; }   // así se ve en el JComboBox
}
