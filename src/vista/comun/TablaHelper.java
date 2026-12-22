package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/** Tablas de solo lectura con el mismo aspecto en todas las pantallas (el de los mockups). */
public final class TablaHelper {
    private TablaHelper() { }

    public static DefaultTableModel modeloSoloLectura(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;                          // el usuario no edita la tabla a mano
            }
        };
    }

    public static JTable tabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(34);
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(new java.awt.Color(0xEDF0F3));
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setSelectionBackground(Estilos.SELECCION);
        tabla.setSelectionForeground(Estilos.TEXTO);
        tabla.setFillsViewportHeight(true);
        tabla.setAutoCreateRowSorter(true);            // ordenar con clic en el encabezado
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setDefaultRenderer(new Cabecera());
        tabla.setDefaultRenderer(Object.class, conRelleno());
        return tabla;
    }

    /** La tabla dentro de su JScrollPane con el borde de tarjeta. */
    public static JScrollPane conScroll(JTable tabla) {
        JScrollPane s = new JScrollPane(tabla);
        s.setBorder(BorderFactory.createLineBorder(Estilos.BORDE, 1, true));
        s.setViewportBorder(BorderFactory.createEmptyBorder());      // evita la doble línea de Nimbus
        s.getViewport().setBackground(Estilos.BLANCO);
        s.setBackground(Estilos.BLANCO);
        BarraDelgada.aplicar(s);
        return s;
    }

    /** Muestra la columna como chips de color (estados, categorías, roles). */
    public static void columnaChip(JTable tabla, int columna) {
        tabla.getColumnModel().getColumn(columna).setCellRenderer(new ChipRenderer());
        minimo(tabla, columna, 118);                   // que quepa "Programada" o "Administrador"
    }

    /** Ancho mínimo en píxeles de una columna (horas, números cortos), para que no salga "08:...". */
    public static void minimo(JTable tabla, int columna, int pixeles) {
        tabla.getColumnModel().getColumn(columna).setMinWidth(pixeles);
    }

    /** Alinea una columna a la derecha (valores en pesos, cantidades). */
    public static void columnaDerecha(JTable tabla, int columna) {
        DefaultTableCellRenderer r = conRelleno();
        r.setHorizontalAlignment(SwingConstants.RIGHT);
        tabla.getColumnModel().getColumn(columna).setCellRenderer(r);
    }

    /** Anchos relativos de las columnas, como los porcentajes del mockup. */
    public static void anchos(JTable tabla, int... pesos) {
        for (int i = 0; i < pesos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(pesos[i] * 10);
        }
    }

    /** Deja la tabla sin fila elegida y sin fila activa (la del borde punteado). */
    public static void quitarSeleccion(JTable tabla) {
        tabla.clearSelection();
        tabla.getSelectionModel().setAnchorSelectionIndex(-1);
        tabla.getSelectionModel().setLeadSelectionIndex(-1);
    }

    /** Fila elegida pasada al índice del modelo (por si la tabla está ordenada). -1 si no hay. */
    public static int filaModelo(JTable tabla) {
        int vista = tabla.getSelectedRow();
        return vista < 0 ? -1 : tabla.convertRowIndexToModel(vista);
    }

    private static DefaultTableCellRenderer conRelleno() {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco,
                                                           int fila, int col) {
                super.getTableCellRendererComponent(t, v, sel, false, fila, col);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return this;
            }
        };
        return r;
    }

    /** Encabezado gris azulado con letra azul en negrita. */
    private static final class Cabecera extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco,
                                                       int fila, int col) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, false, false, fila, col);
            l.setOpaque(true);
            l.setBackground(Estilos.CABECERA_TABLA);
            l.setForeground(Estilos.AZUL);
            l.setFont(l.getFont().deriveFont(Font.BOLD));
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new java.awt.Color(0xD3DBE3)),
                    BorderFactory.createEmptyBorder(9, 12, 9, 12)));
            return l;
        }
    }
}
