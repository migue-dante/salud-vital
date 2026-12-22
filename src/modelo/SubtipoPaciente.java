package modelo;

/**
 * CORRECCIÓN ENTREGA 1 (observación 3): "Los tipos de paciente son una especialización de paciente,
 * no una entidad aparte".
 *
 * Antes: el MER tenía la entidad TIPO_PACIENTE unida a PACIENTE por la relación "pertenece",
 * y en el código la categoría viajaba como un String suelto ("afiliado", "particular", "convenio").
 *
 * Ahora: PACIENTE es un supertipo con tres subtipos (especialización disjunta y total):
 *   - AFILIADO   -> guarda aseguradora, número y fecha de afiliación (tabla paciente_afiliado).
 *   - PARTICULAR -> no tiene datos propios, solo el valor del discriminador.
 *   - CONVENIO   -> guarda el convenio empresarial (tabla paciente_convenio).
 * Este enum es el discriminador de la especialización (columna paciente.categoria). Ya no existe
 * un catálogo de tipos de paciente: los tres subtipos son fijos porque cada uno tiene datos distintos.
 * El orden coincide con el selector "Afiliado | Particular | Convenio" de PacientesPanel.
 */
public enum SubtipoPaciente {
    AFILIADO("afiliado"),
    PARTICULAR("particular"),
    CONVENIO("convenio");

    private final String valorBD;   // el texto exacto que acepta el CHECK de paciente.categoria

    SubtipoPaciente(String valorBD) { this.valorBD = valorBD; }

    public String getValorBD() { return valorBD; }

    /** Convierte el valor de la columna paciente.categoria en el subtipo. */
    public static SubtipoPaciente desdeBD(String valor) {
        for (SubtipoPaciente s : values()) {
            if (s.valorBD.equalsIgnoreCase(valor == null ? "" : valor.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Subtipo de paciente desconocido: " + valor);
    }

    /** En pantalla se muestra igual que en la base: "afiliado", "particular" o "convenio". */
    @Override
    public String toString() {
        return valorBD;
    }
}
