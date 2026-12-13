package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.JTextArea;
import java.awt.Color;
import java.awt.Component;

/**
 * Mensaje dentro de la pantalla (verde, amarillo o rojo), en vez de una ventana emergente.
 * Empieza oculto; se muestra con exito(), alerta() o error().
 */
public class Aviso extends JTextArea {

    public Aviso() {
        setEditable(false);
        setFocusable(false);
        setLineWrap(true);
        setWrapStyleWord(true);
        setOpaque(true);
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setVisible(false);
    }

    public void exito(String texto) { mostrar(texto, 0xDDF1F1, 0x05595C, 0xBFE0E0); }
    public void alerta(String texto) { mostrar(texto, 0xFFF4E0, 0x5C3A00, 0xE9B35F); }
    public void error(String texto) { mostrar(texto, 0xFBE4E2, 0x8C1D18, 0xE2A29C); }
    public void info(String texto) { mostrar(texto, 0xE3EEF7, 0x0B4778, 0xC4D7E8); }

    public void ocultar() {
        setVisible(false);
    }

    private void mostrar(String texto, int fondo, int letra, int borde) {
        setText(texto);
        setBackground(new Color(fondo));
        setForeground(new Color(letra));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(borde), 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)));
        setVisible(true);
        revalidate();
    }
}
