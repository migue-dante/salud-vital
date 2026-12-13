package vista.admin;

import modelo.Catalogo;
import modelo.ConvenioNuevo;
import modelo.ConvenioResumen;
import modelo.DescuentoConvenio;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import servicio.ConvenioService;
import util.Formato;
import util.Validador;
import vista.comun.Aviso;
import vista.comun.BarraDelgada;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Convenios (HU-14): descuentos por tipo de consulta, beneficios y vigencia de cada convenio. */
public class ConveniosPanel extends Pantalla {
    private final ConvenioService servicio = new ConvenioService();
    private final CatalogoService catalogos = new CatalogoService();

    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Convenio", "Empresa", "Vence", "Estado");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private List<ConvenioResumen> lista = new ArrayList<>();

    private final JLabel lblTitulo = Estilos.subtitulo("Nuevo convenio");
    private final JComboBox<ItemCatalogo> cboEmpresa = new JComboBox<>();
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtInicio = new JTextField();
    private final JTextField txtFin = new JTextField();
    private final JTextArea txtBeneficios = new JTextArea(3, 20);
    private final JPanel panelDescuentos = new JPanel(new GridLayout(0, 2, 10, 6));
    private final Map<ItemCatalogo, JCheckBox> aplica = new LinkedHashMap<>();
    private final Map<ItemCatalogo, JTextField> porcentajes = new LinkedHashMap<>();
    private final Aviso aviso = new Aviso();
    private final Boton btnGuardar = Boton.primario("Guardar convenio");
    private int idActual = 0;

    public ConveniosPanel() {
        super("Convenios", "Defina descuentos, beneficios y vigencia de cada convenio empresarial (HU-14).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarFormulario(), 0.5));
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    private JComponent armarLista() {
        Boton btnNuevo = Boton.secundario("+ Nuevo convenio");
        btnNuevo.addActionListener(e -> limpiar());
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(Estilos.subtitulo("Convenios empresariales"), BorderLayout.WEST);
        barra.add(btnNuevo, BorderLayout.EAST);

        TablaHelper.columnaChip(tabla, 3);
        TablaHelper.anchos(tabla, 34, 28, 20, 18);
        TablaHelper.minimo(tabla, 2, 86);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                abrirElegido();
            }
        });

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(barra, BorderLayout.NORTH);
        p.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        p.add(Estilos.ayuda("Un convenio vencido deja de dar descuento el día siguiente a su fecha de fin "
                + "(HU-14 caso 3). Las empresas se crean en Catálogos."), BorderLayout.SOUTH);
        return p;
    }

    private JComponent armarFormulario() {
        txtBeneficios.setLineWrap(true);
        txtBeneficios.setWrapStyleWord(true);
        txtBeneficios.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane beneficios = new JScrollPane(txtBeneficios,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        beneficios.setBorder(BorderFactory.createLineBorder(Estilos.BORDE_CAMPO, 1, true));
        beneficios.setPreferredSize(new Dimension(200, 64));
        BarraDelgada.aplicar(beneficios);
        panelDescuentos.setOpaque(false);
        panelDescuentos.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnGuardar.addActionListener(e -> guardar());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnGuardar);

        JPanel form = Estilos.tarjetaVertical();
        form.add(lblTitulo);
        form.add(Estilos.seccion("Datos del convenio"));
        form.add(Estilos.rejilla(2,
                Estilos.campo("Empresa", cboEmpresa),
                Estilos.campo("Nombre del convenio", txtNombre),
                Estilos.campo("Fecha de inicio (AAAA-MM-DD)", txtInicio),
                Estilos.campo("Fecha de fin (AAAA-MM-DD)", txtFin)));
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.campo("Beneficios", beneficios));
        form.add(Estilos.seccion("Descuento por tipo de consulta"));
        form.add(panelDescuentos);
        form.add(Estilos.ayuda("Marque a qué tipos aplica y escriba el porcentaje, entre 0 % y 100 %."));
        form.add(Box.createVerticalStrut(12));
        form.add(aviso);
        form.add(Box.createVerticalStrut(12));
        form.add(botones);

        JScrollPane scroll = Estilos.scrollVertical(form);
        return scroll;
    }

    private void cargar() {
        SegundoPlano.ejecutar(this, () -> new Object[]{servicio.listar(),
                catalogos.listarActivos(Catalogo.EMPRESA), catalogos.listarActivos(Catalogo.TIPO_CONSULTA)}, d -> {
            @SuppressWarnings("unchecked") List<ConvenioResumen> cs = (List<ConvenioResumen>) d[0];
            @SuppressWarnings("unchecked") List<ItemCatalogo> empresas = (List<ItemCatalogo>) d[1];
            @SuppressWarnings("unchecked") List<ItemCatalogo> tipos = (List<ItemCatalogo>) d[2];
            lista = new ArrayList<>(cs);
            LocalDate hoy = LocalDate.now();
            modelo.setRowCount(0);
            for (ConvenioResumen c : lista) {
                modelo.addRow(new Object[]{c.nombre(), c.empresa(), Formato.fecha(c.fechaFin()), c.estado(hoy)});
            }
            cboEmpresa.removeAllItems();
            empresas.forEach(cboEmpresa::addItem);
            panelDescuentos.removeAll();
            aplica.clear();
            porcentajes.clear();
            for (ItemCatalogo t : tipos) {
                JCheckBox c = new JCheckBox(t.nombre());
                c.setOpaque(false);
                JTextField p = new JTextField(4);
                p.setHorizontalAlignment(JTextField.RIGHT);
                p.setEnabled(false);
                c.addActionListener(e -> p.setEnabled(c.isSelected()));
                aplica.put(t, c);
                porcentajes.put(t, p);
                JPanel campo = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));   // [ 15 ] %
                campo.setOpaque(false);
                campo.add(p);
                campo.add(Estilos.etiqueta("%", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
                panelDescuentos.add(c);
                panelDescuentos.add(campo);
            }
            panelDescuentos.revalidate();
        });
    }

    private void abrirElegido() {
        int fila = TablaHelper.filaModelo(tabla);
        if (fila < 0) {
            return;
        }
        ConvenioResumen c = lista.get(fila);
        SegundoPlano.ejecutar(this, () -> servicio.descuentos(c.idConvenio()), descuentos -> {
            idActual = c.idConvenio();
            lblTitulo.setText(c.nombre());
            for (int i = 0; i < cboEmpresa.getItemCount(); i++) {
                if (cboEmpresa.getItemAt(i).id() == c.idEmpresa()) {
                    cboEmpresa.setSelectedIndex(i);
                }
            }
            txtNombre.setText(c.nombre());
            txtInicio.setText(c.fechaInicio().toString());
            txtFin.setText(c.fechaFin().toString());
            txtBeneficios.setText(c.beneficios());
            aplica.forEach((tipo, check) -> {
                DescuentoConvenio d = descuentos.stream()
                        .filter(x -> x.idTipoConsulta() == tipo.id()).findFirst().orElse(null);
                check.setSelected(d != null);
                porcentajes.get(tipo).setEnabled(d != null);
                porcentajes.get(tipo).setText(d == null ? "" : d.porcentaje().stripTrailingZeros().toPlainString());
            });
            aviso.ocultar();
        });
    }

    private void limpiar() {
        idActual = 0;
        tabla.clearSelection();
        lblTitulo.setText("Nuevo convenio");
        txtNombre.setText("");
        txtInicio.setText(LocalDate.now().toString());
        txtFin.setText(LocalDate.now().plusYears(1).toString());
        txtBeneficios.setText("");
        aplica.values().forEach(c -> c.setSelected(false));
        porcentajes.values().forEach(p -> {
            p.setText("");
            p.setEnabled(false);
        });
        aviso.ocultar();
    }

    private void guardar() {
        ItemCatalogo empresa = (ItemCatalogo) cboEmpresa.getSelectedItem();
        LocalDate inicio = Validador.fecha(txtInicio.getText());
        LocalDate fin = Validador.fecha(txtFin.getText());
        if (empresa == null || Validador.vacio(txtNombre.getText())) {
            aviso.error("Elija la empresa y escriba el nombre del convenio.");
            return;
        }
        if (inicio == null || fin == null) {
            aviso.error("Escriba las fechas de inicio y fin como AAAA-MM-DD.");
            return;
        }
        List<DescuentoConvenio> descuentos = new ArrayList<>();
        for (Map.Entry<ItemCatalogo, JCheckBox> e : aplica.entrySet()) {
            if (!e.getValue().isSelected()) {
                continue;
            }
            BigDecimal p = Validador.porcentaje(porcentajes.get(e.getKey()).getText());
            if (p == null) {                                                         // HU-14 caso 2
                aviso.error("El descuento de " + e.getKey().nombre() + " debe estar entre 0 % y 100 %.");
                return;
            }
            descuentos.add(new DescuentoConvenio(e.getKey().id(), e.getKey().nombre(), p));
        }
        ConvenioNuevo convenio = new ConvenioNuevo(idActual, empresa.id(), txtNombre.getText().trim(),
                txtBeneficios.getText().trim(), inicio, fin);
        btnGuardar.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> servicio.guardar(convenio, descuentos), id -> {
            aviso.exito("Convenio guardado con " + descuentos.size() + " descuentos. Se aplica a sus pacientes "
                    + "mientras esté vigente.");
            cargar();
        }, () -> btnGuardar.setEnabled(true));
    }
}
