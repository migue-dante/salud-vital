package vista.comun;

import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.FlowLayout;

/** Dibuja una columna de la tabla como chips de color (estado, categoría, rol). */
public class ChipRenderer implements TableCellRenderer {
    private final JPanel celda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
    private final Chip chip = new Chip();

    public ChipRenderer() {
        celda.add(chip);
    }

    @Override
    public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionada,
                                                   boolean foco, int fila, int columna) {
        celda.setBackground(seleccionada ? tabla.getSelectionBackground() : java.awt.Color.WHITE);
        chip.setTexto(valor == null ? "" : valor.toString());
        return celda;
    }
}
