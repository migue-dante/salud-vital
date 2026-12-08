package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/** Base provisional para las pantallas que Juan Márquez todavía no ha construido. */
public class PanelEnConstruccion extends JPanel {

    public PanelEnConstruccion(String titulo, String historias) {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(Estilos.titulo(titulo), BorderLayout.NORTH);
        add(new JLabel("Pantalla en construcción (" + historias + ")."), BorderLayout.CENTER);
    }
}
