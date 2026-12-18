package vista.comun;

import util.MensajesBD;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.sql.SQLException;

/** Muestra un error de la base o del negocio con un mensaje entendible para el usuario. */
public final class MensajeError {

    private MensajeError() { }

    /**
     * SQLException: se traduce con MensajesBD.
     * IllegalArgumentException: es una regla del negocio que el servicio rechazó; su mensaje ya es para el usuario.
     */
    public static void mostrar(Component padre, Exception causa) {
        String mensaje;
        if (causa instanceof SQLException) {
            mensaje = MensajesBD.traducir((SQLException) causa);
        } else if (causa instanceof IllegalArgumentException) {
            mensaje = causa.getMessage();
        } else {
            causa.printStackTrace();
            mensaje = "No se pudo completar la operación.";
        }
        JOptionPane.showMessageDialog(padre, mensaje, "Salud Vital", JOptionPane.WARNING_MESSAGE);
    }
}
