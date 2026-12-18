package modelo;

/** Estados de una cita y transiciones permitidas (sección 7 del plan maestro). */
public enum EstadoCita {
    PROGRAMADA("programada"),
    EN_CURSO("en curso"),
    FINALIZADA("finalizada"),
    CANCELADA("cancelada"),
    NO_ASISTIO("no asistio");

    private final String valorBD;   // el texto exacto que acepta el CHECK de la tabla cita

    EstadoCita(String valorBD) { this.valorBD = valorBD; }

    public String getValorBD() { return valorBD; }

    public boolean puedePasarA(EstadoCita destino) {
        switch (this) {
            case PROGRAMADA:
                return destino == EN_CURSO || destino == CANCELADA || destino == NO_ASISTIO;
            case EN_CURSO:
                return destino == FINALIZADA;
            default:
                return false; // finalizada, cancelada y no asistio son finales
        }
    }

    public static EstadoCita desdeBD(String valor) {
        for (EstadoCita e : values()) {
            if (e.valorBD.equals(valor)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Estado desconocido: " + valor);
    }
}
