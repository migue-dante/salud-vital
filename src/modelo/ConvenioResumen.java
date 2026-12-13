package modelo;

import java.time.LocalDate;

/** Un convenio en las listas y en el formulario de convenios. */
public record ConvenioResumen(int idConvenio, int idEmpresa, String nombre, String empresa, String beneficios,
                              LocalDate fechaInicio, LocalDate fechaFin, boolean activo) {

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
