package modelo;

import java.time.LocalDate;
import java.util.List;

/**
 * Datos del formulario de registro de paciente.
 * Según el subtipo: afiliado usa idAseguradora, numAfiliacion y fechaAfiliacion;
 * convenio usa idConvenio; particular no usa ninguno de esos (van en null).
 *
 * CORRECCIÓN ENTREGA 1 (observación 3): el campo categoria pasó de String a SubtipoPaciente,
 * porque el tipo de paciente ya no es una entidad (TIPO_PACIENTE) sino el discriminador de la
 * especialización PACIENTE -> AFILIADO / PARTICULAR / CONVENIO.
 */
public class PacienteNuevo {
    private final String tipoDocumento;
    private final String numDocumento;
    private final String primerNombre;
    private final String segundoNombre;
    private final String primerApellido;
    private final String segundoApellido;
    private final LocalDate fechaNacimiento;
    private final String sexo;
    private final String email;
    private final String calle;
    private final String barrio;
    private final String ciudad;
    private final List<String> telefonos;
    private final SubtipoPaciente categoria;
    private final Integer idAseguradora;
    private final String numAfiliacion;
    private final LocalDate fechaAfiliacion;
    private final Integer idConvenio;
    private final Integer idCodeudor;

    public PacienteNuevo(String tipoDocumento, String numDocumento, String primerNombre, String segundoNombre, String primerApellido, String segundoApellido, LocalDate fechaNacimiento, String sexo, String email, String calle, String barrio, String ciudad, List<String> telefonos, SubtipoPaciente categoria, Integer idAseguradora, String numAfiliacion, LocalDate fechaAfiliacion, Integer idConvenio, Integer idCodeudor) {
        this.tipoDocumento = tipoDocumento;
        this.numDocumento = numDocumento;
        this.primerNombre = primerNombre;
        this.segundoNombre = segundoNombre;
        this.primerApellido = primerApellido;
        this.segundoApellido = segundoApellido;
        this.fechaNacimiento = fechaNacimiento;
        this.sexo = sexo;
        this.email = email;
        this.calle = calle;
        this.barrio = barrio;
        this.ciudad = ciudad;
        this.telefonos = telefonos;
        this.categoria = categoria;
        this.idAseguradora = idAseguradora;
        this.numAfiliacion = numAfiliacion;
        this.fechaAfiliacion = fechaAfiliacion;
        this.idConvenio = idConvenio;
        this.idCodeudor = idCodeudor;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNumDocumento() {
        return numDocumento;
    }

    public String getPrimerNombre() {
        return primerNombre;
    }

    public String getSegundoNombre() {
        return segundoNombre;
    }

    public String getPrimerApellido() {
        return primerApellido;
    }

    public String getSegundoApellido() {
        return segundoApellido;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public String getSexo() {
        return sexo;
    }

    public String getEmail() {
        return email;
    }

    public String getCalle() {
        return calle;
    }

    public String getBarrio() {
        return barrio;
    }

    public String getCiudad() {
        return ciudad;
    }

    public List<String> getTelefonos() {
        return telefonos;
    }

    public SubtipoPaciente getCategoria() {
        return categoria;
    }

    public Integer getIdAseguradora() {
        return idAseguradora;
    }

    public String getNumAfiliacion() {
        return numAfiliacion;
    }

    public LocalDate getFechaAfiliacion() {
        return fechaAfiliacion;
    }

    public Integer getIdConvenio() {
        return idConvenio;
    }

    public Integer getIdCodeudor() {
        return idCodeudor;
    }
}
