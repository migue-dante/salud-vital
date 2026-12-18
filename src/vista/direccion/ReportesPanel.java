package vista.direccion;

import modelo.TipoReporte;
import vista.comun.Aviso;
import vista.comun.BarraDelgada;
import vista.comun.Boton;
import vista.comun.CampoFecha;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Vista de reportes de dirección (HU-18 a HU-24): lista de reportes a la izquierda, filtros y resultado a la derecha.
 * Los eventos y la lógica (qué filtros usa cada reporte) están en controlador.ControladorReportes.
 */
public class ReportesPanel extends Pantalla {
    private final JList<TipoReporte> lista = new JList<>(TipoReporte.values());

    // Filtros (se muestran u ocultan según el reporte)
    private final JTextField txtDocumento = new JTextField(12);
    private final CampoFecha txtDesde = new CampoFecha(LocalDate.now().withDayOfMonth(1));
    private final CampoFecha txtHasta = new CampoFecha(LocalDate.now());
    private final JComboBox<Object> cboEspecialidad = new JComboBox<>();
    private final JSpinner spnAnio = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2020, 2100, 1));
    private final JComboBox<String> cboMes = new JComboBox<>();
    private final JSpinner spnLimite = new JSpinner(new SpinnerNumberModel(5, 1, 50, 1));
    private final Map<String, JComponent> filtros = new LinkedHashMap<>();

    private final JLabel lblTitulo = Estilos.subtitulo(" ");
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura();
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Aviso aviso = new Aviso();
    private final Boton btnGenerar = Boton.oscuro("Generar reporte");

    public ReportesPanel() {
        super("Reportes", "Elija un reporte, ajuste los filtros y genere la tabla de resultados (HU-18 a HU-24).");
        for (Month m : Month.values()) {
            String nombre = m.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es"));
            cboMes.addItem(nombre.substring(0, 1).toUpperCase() + nombre.substring(1));
        }
        cboMes.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        setCuerpo(Estilos.dosColumnas(armarLista(), armarResultado(), 0.27));
    }

    private JComponent armarLista() {
        lista.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        lista.setFixedCellHeight(-1);
        lista.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foco) {
                JLabel c = (JLabel) super.getListCellRendererComponent(l, v, i, sel, false);
                String[] partes = v.toString().split(" · ", 2);     // "HU-18" arriba y el nombre debajo
                c.setText("<html><div style='width:170px'><span style='font-size:9px;color:#066E71'>" + partes[0]
                        + "</span><br>" + partes[partes.length - 1] + "</div></html>");
                c.setOpaque(true);
                c.setBackground(sel ? Estilos.SELECCION : Color.WHITE);
                c.setForeground(sel ? Estilos.AZUL : Estilos.TEXTO);
                c.setFont(c.getFont().deriveFont(sel ? Font.BOLD : Font.PLAIN, 13f));
                c.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 3, 0, 0, sel ? Estilos.TURQUESA : Color.WHITE),
                        BorderFactory.createEmptyBorder(10, 12, 10, 12)));
                return c;
            }
        });
        JScrollPane scroll = new JScrollPane(lista,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createLineBorder(Estilos.BORDE, 1, true));
        scroll.setViewportBorder(BorderFactory.createEmptyBorder());
        BarraDelgada.aplicar(scroll);
        return scroll;
    }

    private JComponent armarResultado() {
        filtros.put("documento", Estilos.campo("Documento del paciente", txtDocumento));
        filtros.put("desde", Estilos.campo("Desde", txtDesde));
        filtros.put("hasta", Estilos.campo("Hasta", txtHasta));
        filtros.put("especialidad", Estilos.campo("Especialidad", cboEspecialidad));
        spnAnio.setEditor(new JSpinner.NumberEditor(spnAnio, "#"));     // "2026", no "2,026"
        filtros.put("anio", Estilos.campo("Año", spnAnio));
        filtros.put("mes", Estilos.campo("Mes", cboMes));
        filtros.put("limite", Estilos.campo("Cuántos mostrar", spnLimite));
        cboEspecialidad.setPreferredSize(new Dimension(170, 30));

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        barra.setBackground(Color.WHITE);
        barra.setBorder(Estilos.bordeTarjeta(14));
        for (String clave : new String[]{"documento", "desde", "hasta", "especialidad", "anio", "mes", "limite"}) {
            barra.add(filtros.get(clave));
        }
        JPanel boton = new JPanel(new BorderLayout());
        boton.setOpaque(false);
        boton.add(btnGenerar, BorderLayout.SOUTH);
        barra.add(boton);

        JPanel arriba = new JPanel(new BorderLayout(0, 12));
        arriba.setOpaque(false);
        arriba.add(barra, BorderLayout.NORTH);
        arriba.add(lblTitulo, BorderLayout.CENTER);
        arriba.add(aviso, BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(arriba, BorderLayout.NORTH);
        p.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        return p;
    }

    /** Muestra solo los filtros que usa el reporte elegido y deja el resultado en blanco. */
    public void prepararReporte(String titulo, List<String> filtrosQueUsa) {
        for (Map.Entry<String, JComponent> filtro : filtros.entrySet()) {
            filtro.getValue().setVisible(filtrosQueUsa.contains(filtro.getKey()));
        }
        lblTitulo.setText(titulo);
        modelo.setRowCount(0);
        modelo.setColumnCount(0);
        aviso.ocultar();
        revalidate();
        repaint();
    }

    /** Pinta la tabla del resultado; la columna "Estado", si existe, sale como chip de color. */
    public void mostrarResultado(List<String> columnas, List<Object[]> filas) {
        modelo.setRowCount(0);
        modelo.setColumnIdentifiers(columnas.toArray());
        for (Object[] fila : filas) {
            modelo.addRow(fila);
        }
        int estado = columnas.indexOf("Estado");
        if (estado >= 0) {
            TablaHelper.columnaChip(tabla, estado);
        }
    }

    public JList<TipoReporte> getLista() {
        return lista;
    }

    public JTextField getTxtDocumento() {
        return txtDocumento;
    }

    public CampoFecha getTxtDesde() {
        return txtDesde;
    }

    public CampoFecha getTxtHasta() {
        return txtHasta;
    }

    public JComboBox<Object> getCboEspecialidad() {
        return cboEspecialidad;
    }

    public JSpinner getSpnAnio() {
        return spnAnio;
    }

    public JComboBox<String> getCboMes() {
        return cboMes;
    }

    public JSpinner getSpnLimite() {
        return spnLimite;
    }

    public Boton getBtnGenerar() {
        return btnGenerar;
    }

    public Aviso getAviso() {
        return aviso;
    }
}
