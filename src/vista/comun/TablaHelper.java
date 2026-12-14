package vista.comun;

import javax.swing.AbstractCellEditor;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.function.IntFunction;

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

    /**
     * Igual que modeloSoloLectura, pero la ÚLTIMA columna es de acciones (botones por fila, ver columnaAcciones):
     * esa columna tiene que ser "editable" para que los botones reciban el clic.
     */
    public static DefaultTableModel modeloConAcciones(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return columna == columnas.length - 1;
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

    /**
     * Celdas de dos líneas (valor DosLineas): texto principal y detalle gris debajo, como "paciente / tipo de consulta"
     * en las tablas del mockup. Sube la altura de las filas para que quepan las dos líneas.
     */
    public static void columnaDosLineas(JTable tabla, int columna) {
        tabla.setRowHeight(Math.max(tabla.getRowHeight(), 46));
        tabla.getColumnModel().getColumn(columna).setCellRenderer(new RenderDosLineas());
    }

    /** Número grande en negrita azul (el N.º de turno del mockup). */
    public static void columnaDestacada(JTable tabla, int columna) {
        DefaultTableCellRenderer r = conRelleno();
        r.setFont(r.getFont().deriveFont(Font.BOLD, 18f));
        r.setForeground(Estilos.AZUL);
        tabla.getColumnModel().getColumn(columna).setCellRenderer(new TableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int f, int c) {
                Component comp = r.getTableCellRendererComponent(t, v, sel, foco, f, c);
                comp.setFont(t.getFont().deriveFont(Font.BOLD, 18f));
                comp.setForeground(Estilos.AZUL);
                return comp;
            }
        });
    }

    /**
     * Botones pequeños dentro de cada fila ("Llegó", "Cancelar"...), como la columna "Acciones" del mockup.
     * accionesDeFila recibe el índice de la fila EN EL MODELO (ya convertido si la tabla está ordenada)
     * y devuelve sus botones; una lista vacía muestra "—". El modelo debe venir de modeloConAcciones.
     */
    public static void columnaAcciones(JTable tabla, int columna, IntFunction<List<Accion>> accionesDeFila) {
        CeldaAcciones celda = new CeldaAcciones(tabla, accionesDeFila);
        tabla.getColumnModel().getColumn(columna).setCellRenderer(celda);
        tabla.getColumnModel().getColumn(columna).setCellEditor(celda);
        tabla.setRowHeight(Math.max(tabla.getRowHeight(), 40));
    }

    /**
     * Convierte una tabla de UNA columna (valores FilaTarjeta) en una lista de tarjetas seleccionables, como las
     * listas de Tarifas y Convenios del mockup: sin encabezado, filas altas y una barra verde a la izquierda
     * en la elegida. La selección se sigue leyendo con filaModelo, igual que en cualquier tabla.
     */
    public static void comoTarjetas(JTable tabla) {
        tabla.setTableHeader(null);
        tabla.setShowHorizontalLines(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setRowHeight(64);
        tabla.setAutoCreateRowSorter(false);
        tabla.setRowSorter(null);
        tabla.getColumnModel().getColumn(0).setCellRenderer(new RenderTarjeta());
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

    /** Dibuja un DosLineas: el título arriba y el detalle en gris y más pequeño abajo. */
    private static final class RenderDosLineas extends JPanel implements TableCellRenderer {
        private final JLabel titulo = new JLabel();
        private final JLabel detalle = new JLabel();

        RenderDosLineas() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            detalle.setForeground(Estilos.TEXTO_SUAVE);
            add(Box.createVerticalGlue());
            add(titulo);
            add(detalle);
            add(Box.createVerticalGlue());
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int f, int c) {
            setBackground(sel ? t.getSelectionBackground() : Estilos.BLANCO);
            titulo.setFont(t.getFont());
            titulo.setForeground(Estilos.TEXTO);
            detalle.setFont(t.getFont().deriveFont(12f));
            if (v instanceof DosLineas d) {
                titulo.setText(d.titulo());
                detalle.setText(d.detalle() == null ? " " : d.detalle());
            } else {
                titulo.setText(v == null ? "" : v.toString());
                detalle.setText(" ");
            }
            return this;
        }
    }

    /** Dibuja una FilaTarjeta: textos a la izquierda; precio o chip a la derecha. */
    private static final class RenderTarjeta extends JPanel implements TableCellRenderer {
        private final JLabel titulo = new JLabel();
        private final JLabel detalle = new JLabel();
        private final JLabel valor = new JLabel();
        private final Chip chip = new Chip();
        private final JPanel derecha = new JPanel(new java.awt.GridBagLayout());

        RenderTarjeta() {
            super(new java.awt.BorderLayout(12, 0));
            JPanel textos = new JPanel();
            textos.setOpaque(false);
            textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
            textos.add(Box.createVerticalGlue());
            textos.add(titulo);
            textos.add(detalle);
            textos.add(Box.createVerticalGlue());
            titulo.setForeground(Estilos.TEXTO);
            detalle.setForeground(Estilos.TEXTO_SUAVE);
            valor.setForeground(Estilos.AZUL);
            derecha.setOpaque(false);
            derecha.add(valor);
            derecha.add(chip);
            add(textos, java.awt.BorderLayout.CENTER);
            add(derecha, java.awt.BorderLayout.EAST);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int f, int c) {
            FilaTarjeta fila = v instanceof FilaTarjeta ft ? ft : new FilaTarjeta(String.valueOf(v), null, null, null);
            titulo.setFont(t.getFont().deriveFont(Font.BOLD, 14f));
            detalle.setFont(t.getFont().deriveFont(12f));
            valor.setFont(t.getFont().deriveFont(Font.BOLD, 16f));
            titulo.setText(fila.titulo());
            detalle.setText(fila.detalle());
            detalle.setVisible(fila.detalle() != null);
            valor.setText(fila.valor());
            valor.setVisible(fila.valor() != null);
            chip.setVisible(fila.chip() != null);
            if (fila.chip() != null) {
                chip.setTexto(fila.chip());
            }
            setBackground(sel ? Estilos.SELECCION : Estilos.BLANCO);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new java.awt.Color(0xEDF0F3)),   // línea entre filas
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 3, 0, 0, sel ? Estilos.VERDE : Estilos.BLANCO),
                            BorderFactory.createEmptyBorder(0, 13, 0, 16))));
            return this;
        }
    }

    /**
     * Renderer y editor de la columna de acciones. El renderer solo dibuja los botones; al hacer clic,
     * JTable abre el "editor", que tiene los mismos botones pero de verdad, y el botón hace su acción.
     */
    private static final class CeldaAcciones extends AbstractCellEditor implements TableCellRenderer, TableCellEditor {
        private final JTable tabla;
        private final IntFunction<List<Accion>> accionesDeFila;

        CeldaAcciones(JTable tabla, IntFunction<List<Accion>> accionesDeFila) {
            this.tabla = tabla;
            this.accionesDeFila = accionesDeFila;
        }

        private JPanel armar(int filaVista, boolean seleccionada, boolean conAcciones) {
            JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            p.setOpaque(false);
            List<Accion> acciones = accionesDeFila.apply(tabla.convertRowIndexToModel(filaVista));
            if (acciones.isEmpty()) {
                p.add(Estilos.etiqueta("—", Font.PLAIN, 12f, Estilos.TEXTO_SUAVE));
            }
            for (Accion a : acciones) {
                Boton b = Boton.mini(a.texto(), a.tipo());
                if (conAcciones) {
                    b.addActionListener(e -> {
                        fireEditingStopped();                  // primero se cierra el editor de la celda
                        SwingUtilities.invokeLater(a.alHacer()); // y luego la acción, que puede repintar la tabla
                    });
                }
                p.add(b);
            }
            // GridBagLayout sin restricciones centra el grupo en vertical; el ancla WEST lo deja a la izquierda
            JPanel celda = new JPanel(new java.awt.GridBagLayout());
            celda.setBackground(seleccionada ? tabla.getSelectionBackground() : Estilos.BLANCO);
            java.awt.GridBagConstraints g = new java.awt.GridBagConstraints();
            g.anchor = java.awt.GridBagConstraints.WEST;
            g.weightx = 1;
            g.insets = new java.awt.Insets(0, 6, 0, 6);
            celda.add(p, g);
            return celda;
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foco, int f, int c) {
            return armar(f, sel, false);
        }

        @Override
        public Component getTableCellEditorComponent(JTable t, Object v, boolean sel, int f, int c) {
            return armar(f, true, true);
        }

        @Override
        public Object getCellEditorValue() {
            return "";
        }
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
