package modelo;

import java.time.LocalDate;

/**
 * Las columnas de la tabla persona, tal como las recibe PersonaDAO.insertar.
 * Sirve para pacientes (formulario completo) y para médicos (el formulario solo pide documento,
 * nombres y apellidos; lo demás va en null: bd/ESQUEMA.md, decisión abierta 1).
 */
public record DatosPersona(String tipoDocumento, String numDocumento,
                           String primerNombre, String segundoNombre,
                           String primerApellido, String segundoApellido,
                           LocalDate fechaNacimiento, String sexo, String email,
                           String calle, String barrio, String ciudad) {

    public static DatosPersona de(PacienteNuevo p) {
        return new DatosPersona(p.tipoDocumento(), p.numDocumento(), p.primerNombre(), p.segundoNombre(),
                p.primerApellido(), p.segundoApellido(), p.fechaNacimiento(), letraSexo(p.sexo()), p.email(),
                p.calle(), p.barrio(), p.ciudad());
    }

    /** El formulario de médicos trae "nombres" y "apellidos" juntos: la primera palabra es el primero. */
    public static DatosPersona de(MedicoNuevo m) {
        String[] nombres = partir(m.nombres());
        String[] apellidos = partir(m.apellidos());
        return new DatosPersona(m.tipoDocumento(), m.numDocumento(), nombres[0], nombres[1],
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
