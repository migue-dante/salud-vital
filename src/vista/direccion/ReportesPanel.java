package vista.direccion;

import modelo.Catalogo;
import modelo.ItemCatalogo;
import modelo.TablaReporte;
import modelo.TipoReporte;
import servicio.CatalogoService;
import servicio.ReporteService;
import util.Validador;
import vista.comun.Aviso;
import vista.comun.BarraDelgada;
import vista.comun.Boton;
import vista.comun.CampoFecha;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reportes de dirección (HU-18 a HU-24): lista de reportes a la izquierda, filtros y resultado a la derecha.
 * Cada reporte muestra solo los filtros que usa.
 */
public class ReportesPanel extends Pantalla {
    private final ReporteService servicio = new ReporteService();
    private final CatalogoService catalogos = new CatalogoService();

    private final JList<TipoReporte> lista = new JList<>(TipoReporte.values());

    // Filtros (se muestran u ocultan según el reporte)
    private final JTextField txtDocumento = new JTextField(12);
    private final CampoFecha txtDesde = new CampoFecha(LocalDate.now().withDayOfMonth(1));
    private final CampoFecha txtHasta = new CampoFecha(LocalDate.now());
    private final JComboBox<Object> cboEspecialidad = new JComboBox<>();
    private final JSpinner spnAnio = new JSpinner(new SpinnerNumberModel(LocalDate.now().getYear(), 2020, 2100, 1));
    private final JComboBox<String> cboMes = new JComboBox<>();
    private final JSpinner spnLimite = new JSpinner(new SpinnerNumberModel(5, 1, 50, 1));
    private final Map<String, JComponent> filtros = new HashMap<>();

    private final JLabel lblTitulo = Estilos.subtitulo(" ");
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura();
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Aviso aviso = new Aviso();

    public ReportesPanel() {
        super("Reportes", "Elija un reporte, ajuste los filtros y genere la tabla de resultados (HU-18 a HU-24).");
        for (Month m : Month.values()) {
            String nombre = m.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es"));
            cboMes.addItem(nombre.substring(0, 1).toUpperCase() + nombre.substring(1));
        }
        cboMes.setSelectedIndex(LocalDate.now().getMonthValue() - 1);
        setCuerpo(Estilos.dosColumnas(armarLista(), armarResultado(), 0.27));
    }

    @Override
    public void alMostrar() {
        if (cboEspecialidad.getItemCount() == 0) {
            SegundoPlano.ejecutar(this, () -> catalogos.listarActivos(Catalogo.ESPECIALIDAD), esp -> {
                cboEspecialidad.addItem("Todas");
                esp.forEach(cboEspecialidad::addItem);
            });
        }
        if (lista.getSelectedIndex() < 0) {
            lista.setSelectedIndex(0);
        }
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
        lista.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                elegirReporte();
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
        Boton btnGenerar = Boton.oscuro("Generar reporte");
        btnGenerar.addActionListener(e -> generar());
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

    /** Qué filtros usa cada reporte (según los criterios de aceptación de cada historia). */
    private static List<String> filtrosDe(TipoReporte tipo) {
        switch (tipo) {
            case SERVICIOS_DISPONIBLES:
                return List.of("especialidad"); // HU-18 caso 2
            case CITAS_PACIENTE:
                return List.of("documento", "desde", "hasta"); // HU-19
            case INGRESOS_MENSUALES:
                return List.of("anio", "mes"); // HU-20
            case OCUPACION_MEDICOS:
                return List.of("desde", "hasta", "especialidad"); // HU-21
            case SERVICIOS_MAS_SOLICITADOS:
                return List.of("desde", "hasta", "limite"); // HU-22
            case TASA_CANCELACION:
                return List.of("desde", "hasta", "especialidad"); // HU-23
            case DEUDAS_PENDIENTES:
                return List.of(); // HU-24 no pide filtros
            default:
                return List.of();
        }
    }

    private void elegirReporte() {
        TipoReporte tipo = lista.getSelectedValue();
        if (tipo == null) {
            return;
        }
        List<String> usa = filtrosDe(tipo);
        filtros.forEach((clave, campo) -> campo.setVisible(usa.contains(clave)));
        lblTitulo.setText(tipo.toString());
        modelo.setRowCount(0);
        modelo.setColumnCount(0);
        aviso.ocultar();
        revalidate();
        repaint();
        if (!usa.contains("documento")) {      // los demás tienen filtros con valor por defecto: se ven de una vez
            generar();
        } else {
            aviso.info("Escriba el documento del paciente y pulse Generar reporte.");
        }
    }

    private void generar() {
        TipoReporte tipo = lista.getSelectedValue();
        if (tipo == null) {
            return;
        }
        Map<String, Object> valores = new HashMap<>();
        List<String> usa = filtrosDe(tipo);
        if (usa.contains("documento")) {
            if (Validador.vacio(txtDocumento.getText())) {
                aviso.error("Escriba el documento del paciente.");
                return;
            }
            valores.put("documento", txtDocumento.getText().trim());
        }
        if (usa.contains("desde")) {
            LocalDate desde = txtDesde.getFecha();
            LocalDate hasta = txtHasta.getFecha();
            if (hasta.isBefore(desde)) {
                aviso.error("La fecha final no puede ser anterior a la inicial.");
                return;
            }
            valores.put("desde", desde);
            valores.put("hasta", hasta);
        }
        if (usa.contains("especialidad") && cboEspecialidad.getSelectedItem() instanceof ItemCatalogo esp) {
            valores.put("idEspecialidad", esp.getId());
        }
        if (usa.contains("anio")) {
            valores.put("anio", spnAnio.getValue());
            valores.put("mes", cboMes.getSelectedIndex() + 1);
        }
        if (usa.contains("limite")) {
            valores.put("limite", spnLimite.getValue());
        }
        aviso.ocultar();
        SegundoPlano.ejecutar(this, () -> servicio.ejecutar(tipo, valores), this::mostrar);
    }

    private void mostrar(TablaReporte r) {
        modelo.setRowCount(0);
        modelo.setColumnIdentifiers(r.getColumnas().toArray());
        r.getFilas().forEach(modelo::addRow);
        int estado = r.getColumnas().indexOf("Estado");
        if (estado >= 0) {
            TablaHelper.columnaChip(tabla, estado);
        }
        if (r.getFilas().isEmpty()) {                                    // HU-19 caso 3, HU-20 caso 2
            aviso.info("No hay datos para esos filtros.");
        }
    }
}
