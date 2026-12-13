package vista.comun;

import util.MensajesBD;

import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.sql.SQLException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * Atajo para el patrón de PacientesPanel: el servicio corre en un SwingWorker (fuera del hilo de la
 * interfaz) y el resultado vuelve al hilo de la interfaz. Si algo falla, muestra el mensaje entendible.
 */
public final class SegundoPlano {

    /** Lo que se hace en segundo plano. Puede lanzar SQLException. */
    public interface Trabajo<T> {
        T hacer() throws Exception;
    }

    private SegundoPlano() { }

    public static <T> void ejecutar(Component padre, Trabajo<T> trabajo, Consumer<T> alTerminar) {
        ejecutar(padre, trabajo, alTerminar, () -> { });
    }

    /** Igual, pero siempre corre "alFinal" (salga bien o mal), por ejemplo para volver a habilitar un botón. */
    public static <T> void ejecutar(Component padre, Trabajo<T> trabajo, Consumer<T> alTerminar, Runnable alFinal) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return trabajo.hacer();                       // fuera del hilo de la interfaz
            }

            @Override
            protected void done() {                           // de vuelta en el hilo de la interfaz
                alFinal.run();
                try {
                    alTerminar.accept(get());
                } catch (InterruptedException | ExecutionException ex) {
                    mostrarError(padre, ex.getCause() != null ? ex.getCause() : ex);
                }
            }
        }.execute();
    }

    /**
     * SQLException: se traduce con MensajesBD.
     * IllegalArgumentException: es una regla del negocio que el servicio rechazó; su mensaje ya es para el usuario.
     */
    public static void mostrarError(Component padre, Throwable causa) {
        String mensaje;
        if (causa instanceof SQLException sql) {
            mensaje = MensajesBD.traducir(sql);
        } else if (causa instanceof IllegalArgumentException regla) {
            mensaje = regla.getMessage();
        } else {
            causa.printStackTrace();
            mensaje = "No se pudo completar la operación.";
        }
        JOptionPane.showMessageDialog(padre, mensaje, "Salud Vital", JOptionPane.WARNING_MESSAGE);
    }
}
