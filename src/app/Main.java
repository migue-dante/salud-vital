package app;

import vista.LoginFrame;
import vista.comun.Estilos;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/** Punto de entrada de la aplicación. */
public class Main {
    private static boolean avisando;    // solo se toca en el hilo de la interfaz

    public static void main(String[] args) {
        // Red de seguridad: un error que nadie capturó llega aquí en vez de perderse en la consola.
        Thread.setDefaultUncaughtExceptionHandler((hilo, error) -> {
            error.printStackTrace();                          // la traza completa, para quien programa
            SwingUtilities.invokeLater(Main::avisarError);    // el diálogo siempre en el hilo de la interfaz
        });
        SwingUtilities.invokeLater(() -> {
            Estilos.instalar();                                // colores de los mockups, antes de Nimbus
            try {
                UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");   // aspecto más moderno
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
                // si falla, se queda el aspecto por defecto
            }
            new LoginFrame().setVisible(true);
        });
    }

    /** Avisa al usuario y deja la aplicación abierta para que pueda seguir o cerrarla. */
    private static void avisarError() {
        if (avisando) {
            return;                                           // si el error se repite, no apila diálogos
        }
        avisando = true;
        try {
            JOptionPane.showMessageDialog(null,
                    "Ocurrió un error inesperado. Si se repite, cierre y vuelva a abrir la aplicación.",
                    "Salud Vital", JOptionPane.ERROR_MESSAGE);
        } finally {
            avisando = false;
        }
    }
}
