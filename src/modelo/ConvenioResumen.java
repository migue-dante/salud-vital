package modelo;

import java.time.LocalDate;

/** Un convenio en las listas y en el formulario de convenios. */
public class ConvenioResumen {
    private final int idConvenio;
    private final int idEmpresa;
    private final String nombre;
    private final String empresa;
    private final String beneficios;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private final boolean activo;

    public ConvenioResumen(int idConvenio, int idEmpresa, String nombre, String empresa, String beneficios, LocalDate fechaInicio, LocalDate fechaFin, boolean activo) {
        this.idConvenio = idConvenio;
        this.idEmpresa = idEmpresa;
        this.nombre = nombre;
        this.empresa = empresa;
        this.beneficios = beneficios;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.activo = activo;
    }

    public int getIdConvenio() {
        return idConvenio;
    }

    public int getIdEmpresa() {
        return idEmpresa;
    }

    public String getNombre() {
        return nombre;
    }

    public String getEmpresa() {
        return empresa;
    }

    public String getBeneficios() {
        return beneficios;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }

    public boolean isActivo() {
        return activo;
    }

    /** "vigente", "vencido" o "por iniciar" según la fecha de hoy (HU-03 caso 3, HU-14 caso 3). */
    public String estado(LocalDate hoy) {
        if (hoy.isBefore(fechaInicio)) {
            return "por iniciar";
        }
        return hoy.isAfter(fechaFin) ? "vencido" : "vigente";
    }

    /** Así se ve en un JComboBox. */
    @Override
    public String toString() {
        return nombre + " · " + empresa;
    }
}
