package seguridad;

/**
 * Los tres perfiles de la aplicación. Coinciden con la columna rol de SQL_USUARIO_LOGIN.
 *
 * CORRECCIÓN ENTREGA 1 (observación 4): "Recepcionista y administrador son roles, por lo tanto no son
 * entidades pues no hacen parte de la lógica del negocio".
 *
 * Antes: RECEPCIONISTA y ADMINISTRADOR eran subtipos de EMPLEADO en el MER (con sus propias tablas
 * recepcionista y administrador), y el rol de un usuario "salía del tipo de empleado". Dirección era
 * un ADMINISTRADOR con cargo de director.
 * Ahora: el rol es solo un atributo del USUARIO (columna usuario.rol con CHECK) que controla qué
 * pantallas puede abrir. EMPLEADO solo se especializa en MEDICO, que sí tiene datos del negocio
 * (registro médico, especialidades, horario y supervisor). DIRECTOR es un rol más, al mismo nivel
 * que los otros dos, y lo elige el administrador al crear el usuario (HU-17).
 */
public enum Rol {
    RECEPCIONISTA("recepcionista"),
    ADMINISTRADOR("administrador"),
    DIRECTOR("director");

    private final String valorBD;   // el texto exacto que acepta el CHECK de usuario.rol

    Rol(String valorBD) { this.valorBD = valorBD; }

    public String getValorBD() { return valorBD; }

    /** CORRECCIÓN ENTREGA 1 (obs. 4): convierte usuario.rol en el enum; antes se usaba valueOf(toUpperCase()). */
    public static Rol desdeBD(String valor) {
        for (Rol r : values()) {
            if (r.valorBD.equalsIgnoreCase(valor == null ? "" : valor.trim())) {
                return r;
            }
        }
        throw new IllegalArgumentException("Rol desconocido: " + valor);
    }
}
