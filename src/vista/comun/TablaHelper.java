package vista.comun;

import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Tablas de solo lectura con el mismo aspecto en todas las pantallas. */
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
        tabla.setRowHeight(24);
        tabla.setAutoCreateRowSorter(true);            // ordenar con clic en el encabezado
        tabla.getTableHeader().setReorderingAllowed(false);
        return tabla;
    }
}
