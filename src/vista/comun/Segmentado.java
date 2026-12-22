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
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.util.ArrayList;
import java.util.List;

/**
 * Grupo de opciones pegadas donde solo una queda marcada (categoría del paciente, método de pago).
 * Es un ButtonGroup de JToggleButton con el aspecto del mockup.
 * Para saber cuándo el usuario elige otra opción, el controlador se registra con addActionListener.
 */
public class Segmentado extends JPanel implements ItemListener {
    private final List<JToggleButton> opciones = new ArrayList<>();

    public Segmentado(String... textos) {
        super(new GridLayout(1, textos.length, 0, 0));
        setBorder(BorderFactory.createLineBorder(Estilos.BORDE_CAMPO, 1, true));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        ButtonGroup grupo = new ButtonGroup();
        for (int i = 0; i < textos.length; i++) {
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
            b.addItemListener(this);                  // al marcarse cambia la letra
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

    /** Marca una opción desde el código. No avisa a los escuchas: el controlador sabe que la cambió. */
    public void setSeleccion(int indice) {
        opciones.get(indice).setSelected(true);
    }

    /** El controlador escucha cada opción; con contiene(e.getSource()) sabe que el evento vino de aquí. */
    public void addActionListener(ActionListener escucha) {
        for (JToggleButton b : opciones) {
            b.addActionListener(escucha);
        }
    }

    /** true si el componente que lanzó el evento es una de las opciones de este grupo. */
    public boolean contiene(Object fuente) {
        return opciones.contains(fuente);
    }

    @Override
    public void itemStateChanged(ItemEvent e) {
        pintar();
    }

    private void pintar() {
        for (JToggleButton b : opciones) {
            b.setForeground(b.isSelected() ? Color.WHITE : Estilos.TEXTO);
            b.setFont(b.getFont().deriveFont(b.isSelected() ? Font.BOLD : Font.PLAIN));
        }
    }
}
