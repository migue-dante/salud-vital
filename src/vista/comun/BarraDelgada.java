package vista.comun;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Barra de desplazamiento delgada y sin flechas, como la de los mockups (la de Nimbus es gruesa y gris). */
public class BarraDelgada extends BasicScrollBarUI {
    private static final Color PULGAR = new Color(0xC3CDD6);
    private static final Color PULGAR_ENCIMA = new Color(0x9FB0BF);

    /** Cambia las dos barras de un JScrollPane. */
    public static void aplicar(JScrollPane scroll) {
        preparar(scroll.getVerticalScrollBar(), new Dimension(10, 0));
        preparar(scroll.getHorizontalScrollBar(), new Dimension(0, 10));
    }

    private static void preparar(JScrollBar barra, Dimension tamano) {
        barra.setUI(new BarraDelgada());
        barra.setPreferredSize(tamano);
        barra.setOpaque(false);
        barra.setUnitIncrement(16);
    }

    @Override
    protected JButton createDecreaseButton(int orientacion) {
        return sinFlecha();
    }

    @Override
    protected JButton createIncreaseButton(int orientacion) {
        return sinFlecha();
    }

    private static JButton sinFlecha() {
        JButton b = new JButton();
        Dimension cero = new Dimension(0, 0);
        b.setPreferredSize(cero);
        b.setMinimumSize(cero);
        b.setMaximumSize(cero);
        return b;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
        // sin riel: se ve el fondo de lo que hay detrás
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isThumbRollover() || isDragging ? PULGAR_ENCIMA : PULGAR);
        g2.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
        g2.dispose();
    }
}
