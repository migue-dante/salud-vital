package config;

/**
 * Un solo interruptor para toda la aplicación (antes había uno en cada servicio).
 *   false: los servicios usan PostgreSQL con el SQL de bd/03_consultas.sql. Es el modo normal.
 *   true:  los servicios devuelven datos fijos en memoria, para revisar las pantallas en un PC sin PostgreSQL.
 *          Lo que se guarde en ese modo se pierde al cerrar el programa.
 */
public final class ModoDatos {
    public static final boolean DATOS_DE_MENTIRA = false;

    private ModoDatos() { }
}
