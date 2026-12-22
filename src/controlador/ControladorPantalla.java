package controlador;

/** Lo que el controlador principal le pide a cada pantalla del menú. */
public interface ControladorPantalla {

    /** Se llama cada vez que el usuario abre la pantalla desde el menú (para recargar datos). */
    void alMostrar();
}
