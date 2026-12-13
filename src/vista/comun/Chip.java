package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Etiqueta redondeada de color para categorías y estados ("Afiliado", "Programada", "Vencido"). */
public class Chip extends JLabel {

    public Chip() {
        setFont(getFont().deriveFont(Font.BOLD, 12f));
        setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        setOpaque(false);
    }

    public Chip(String texto) {
        this();
        setTexto(texto);
    }

    /** Cambia el texto y escoge los colores según ese texto (ver Estilos.coloresChip). */
    public void setTexto(String texto) {
        String visible = texto == null || texto.isEmpty() ? "" : texto.substring(0, 1).toUpperCase() + texto.substring(1);
        setText(visible);
        Color[] c = Estilos.coloresChip(texto);
        setBackground(c[0]);
        setForeground(c[1]);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(getBackground());
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), getHeight(), getHeight());
        g2.dispose();
        super.paintComponent(g);
    }
}
