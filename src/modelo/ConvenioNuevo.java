package modelo;

import java.time.LocalDate;

/** Datos del formulario de convenio. idConvenio = 0 cuando es nuevo. */
public class ConvenioNuevo {
    private final int idConvenio;
    private final int idEmpresa;
    private final String nombre;
    private final String beneficios;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;

    public ConvenioNuevo(int idConvenio, int idEmpresa, String nombre, String beneficios, LocalDate fechaInicio, LocalDate fechaFin) {
        this.idConvenio = idConvenio;
        this.idEmpresa = idEmpresa;
        this.nombre = nombre;
        this.beneficios = beneficios;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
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

    public String getBeneficios() {
        return beneficios;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaFin() {
        return fechaFin;
    }
}
