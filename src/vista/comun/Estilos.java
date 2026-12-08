package vista.comun;

import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Font;

/** Colores y estilos comunes de todas las pantallas. */
public final class Estilos {
    public static final Color AZUL = new Color(0x0B4778);
    public static final Color TURQUESA = new Color(0x078F92);

    private Estilos() { }

    public static JLabel titulo(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(etiqueta.getFont().deriveFont(Font.BOLD, 20f));
        etiqueta.setForeground(AZUL);
        return etiqueta;
    }
}
