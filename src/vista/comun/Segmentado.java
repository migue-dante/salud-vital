package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Grupo de opciones pegadas donde solo una queda marcada (categoría del paciente, método de pago).
 * Es un ButtonGroup de JToggleButton con el aspecto del mockup.
 */
public class Segmentado extends JPanel {
    private final List<JToggleButton> opciones = new ArrayList<>();
    private IntConsumer alCambiar = i -> { };

    public Segmentado(String... textos) {
        super(new GridLayout(1, textos.length, 0, 0));
        setBorder(BorderFactory.createLineBorder(Estilos.BORDE_CAMPO, 1, true));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        ButtonGroup grupo = new ButtonGroup();
        for (int i = 0; i < textos.length; i++) {
            final int indice = i;
            JToggleButton b = new JToggleButton(textos[i]) {
                @Override
                protected void paintComponent(Graphics g) {
                    g.setColor(isSelected() ? Estilos.VERDE : Color.WHITE);
                    g.fillRect(0, 0, getWidth(), getHeight());
                    super.paintComponent(g);
                }
            };
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addItemListener(e -> pintar());
            b.addActionListener(e -> alCambiar.accept(indice));
            grupo.add(b);
            opciones.add(b);
            add(b);
        }
        opciones.get(0).setSelected(true);
        pintar();
    }

    public int getSeleccion() {
        for (int i = 0; i < opciones.size(); i++) {
            if (opciones.get(i).isSelected()) {
                return i;
            }
        }
        return -1;
    }

    public String getTextoSeleccionado() {
        int i = getSeleccion();
        return i < 0 ? "" : opciones.get(i).getText();
    }

    public void setSeleccion(int indice) {
        opciones.get(indice).setSelected(true);
        alCambiar.accept(indice);
    }

    /** Qué hacer cuando el usuario elige otra opción. Recibe el índice elegido. */
    public void alCambiar(IntConsumer accion) {
        this.alCambiar = accion;
    }

    private void pintar() {
        for (JToggleButton b : opciones) {
            b.setForeground(b.isSelected() ? Color.WHITE : Estilos.TEXTO);
            b.setFont(b.getFont().deriveFont(b.isSelected() ? Font.BOLD : Font.PLAIN));
        }
    }
}
