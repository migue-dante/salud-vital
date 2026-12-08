package app;

import vista.LoginFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Punto de entrada de la aplicación. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(info.getName())) {
                        UIManager.setLookAndFeel(info.getClassName());   // aspecto más moderno
                    }
                }
            } catch (Exception ignorada) {
                // si falla, se queda el aspecto por defecto
            }
            new LoginFrame().setVisible(true);
        });
    }
}
