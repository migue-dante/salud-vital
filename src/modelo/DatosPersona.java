package modelo;

import java.time.LocalDate;

/**
 * Las columnas de la tabla persona, tal como las recibe PersonaDAO.insertar.
 * Sirve para pacientes (formulario completo) y para médicos (el formulario solo pide documento,
 * nombres y apellidos; lo demás va en null: bd/ESQUEMA.md, decisión abierta 1).
 */
public class DatosPersona {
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

    public DatosPersona(String tipoDocumento, String numDocumento, String primerNombre, String segundoNombre, String primerApellido, String segundoApellido, LocalDate fechaNacimiento, String sexo, String email, String calle, String barrio, String ciudad) {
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

    public static DatosPersona de(PacienteNuevo p) {
        return new DatosPersona(p.getTipoDocumento(), p.getNumDocumento(), p.getPrimerNombre(), p.getSegundoNombre(),
                p.getPrimerApellido(), p.getSegundoApellido(), p.getFechaNacimiento(), letraSexo(p.getSexo()), p.getEmail(),
                p.getCalle(), p.getBarrio(), p.getCiudad());
    }

    /** El formulario de médicos trae "nombres" y "apellidos" juntos: la primera palabra es el primero. */
    public static DatosPersona de(MedicoNuevo m) {
        String[] nombres = partir(m.getNombres());
        String[] apellidos = partir(m.getApellidos());
        return new DatosPersona(m.getTipoDocumento(), m.getNumDocumento(), nombres[0], nombres[1],
                apellidos[0], apellidos[1], null, null, null, null, null, null);
    }

    /** "Femenino" → "F", "Masculino" → "M" (valores de ck_persona_sexo). */
    private static String letraSexo(String sexo) {
        return sexo == null || sexo.isBlank() ? null : sexo.trim().substring(0, 1).toUpperCase();
    }

    /** "Paola Andrea" → {"Paola", "Andrea"}; "Jorge" → {"Jorge", null}. */
    private static String[] partir(String texto) {
        String t = texto == null ? "" : texto.trim().replaceAll("\\s+", " ");
        int espacio = t.indexOf(' ');
        return espacio < 0 ? new String[]{t, null} : new String[]{t.substring(0, espacio), t.substring(espacio + 1)};
    }
}
