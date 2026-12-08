package vista.comun;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Arma formularios de dos columnas (etiqueta | campo) con GridBagLayout. */
public final class FormHelper {
    private final JPanel panel = new JPanel(new GridBagLayout());
    private int fila = 0;

    public FormHelper campo(String etiqueta, JComponent componente) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = fila;
        c.anchor = GridBagConstraints.LINE_END;
        c.insets = new Insets(4, 4, 4, 8);
        panel.add(new JLabel(etiqueta), c);

        c = new GridBagConstraints();
        c.gridx = 1;
        c.gridy = fila;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(4, 0, 4, 4);
        panel.add(componente, c);

        fila++;
        return this;
    }

    public FormHelper botones(JButton... botones) {
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        for (JButton boton : botones) {
            barra.add(boton);
        }
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = fila++;
        c.gridwidth = 2;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(8, 4, 4, 4);
        panel.add(barra, c);
        return this;
    }

    public JPanel panel() {
        return panel;
    }
}
