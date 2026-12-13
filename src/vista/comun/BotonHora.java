package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Botón redondeado para elegir una hora libre ("08:30"). Marcado queda verde, como en el mockup. */
public class BotonHora extends JToggleButton {

    public BotonHora(String texto) {
        super(texto);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        addItemListener(e -> {
            setForeground(isSelected() ? Color.WHITE : Estilos.TEXTO);
            setFont(getFont().deriveFont(isSelected() ? Font.BOLD : Font.PLAIN));
        });
        setForeground(Estilos.TEXTO);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int arco = getHeight();
        g2.setColor(isSelected() ? Estilos.VERDE : (getModel().isRollover() ? Estilos.SELECCION : Estilos.FONDO));
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arco, arco);
        g2.setColor(isSelected() ? Estilos.VERDE : new Color(0xC9D2DA));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arco, arco);
        g2.dispose();
        super.paintComponent(g);
    }
}
