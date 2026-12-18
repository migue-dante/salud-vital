package vista.admin;

import modelo.ItemCatalogo;
import vista.comun.Aviso;
import vista.comun.BarraDelgada;
import vista.comun.Boton;
import vista.comun.CampoFecha;
import vista.comun.Estilos;
import vista.comun.Pantalla;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista de convenios (HU-14): descuentos por tipo de consulta, beneficios y vigencia de cada convenio.
 * Los eventos y la lógica están en controlador.ControladorConvenios.
 */
public class ConveniosPanel extends Pantalla {
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Convenio", "Empresa", "Vence", "Estado");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Boton btnNuevo = Boton.secundario("+ Nuevo convenio");

    private final JLabel lblTitulo = Estilos.subtitulo("Nuevo convenio");
    private final JComboBox<ItemCatalogo> cboEmpresa = new JComboBox<>();
    private final JTextField txtNombre = new JTextField();
    private final CampoFecha txtInicio = new CampoFecha(LocalDate.now());
    private final CampoFecha txtFin = new CampoFecha(LocalDate.now().plusYears(1));
    private final JTextArea txtBeneficios = new JTextArea(3, 20);
    private final JPanel panelDescuentos = new JPanel(new GridLayout(0, 2, 10, 6));
    private final List<JCheckBox> checksDescuento = new ArrayList<>();      // una casilla por tipo de consulta
    private final List<JTextField> txtPorcentajes = new ArrayList<>();       // su porcentaje, en la misma posición
    private final Aviso aviso = new Aviso();
    private final Boton btnGuardar = Boton.primario("Guardar convenio");

    public ConveniosPanel() {
        super("Convenios", "Defina descuentos, beneficios y vigencia de cada convenio empresarial (HU-14).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarFormulario(), 0.5));
    }

    private JComponent armarLista() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(Estilos.subtitulo("Convenios empresariales"), BorderLayout.WEST);
        barra.add(btnNuevo, BorderLayout.EAST);

        TablaHelper.columnaChip(tabla, 3);
        TablaHelper.anchos(tabla, 34, 28, 20, 18);
        TablaHelper.minimo(tabla, 2, 86);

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
                Estilos.campo("Fecha de inicio", txtInicio),
                Estilos.campo("Fecha de fin", txtFin)));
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

    /** Arma una casilla y un campo de porcentaje por cada tipo de consulta, en el mismo orden. */
    public void armarDescuentos(List<String> tiposConsulta) {
        panelDescuentos.removeAll();
        checksDescuento.clear();
        txtPorcentajes.clear();
        for (String tipo : tiposConsulta) {
            JCheckBox c = new JCheckBox(tipo);
            c.setOpaque(false);
            JTextField p = new JTextField(4);
            p.setHorizontalAlignment(JTextField.RIGHT);
            p.setEnabled(false);
            JPanel campo = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));   // [ 15 ] %
            campo.setOpaque(false);
            campo.add(p);
            campo.add(Estilos.etiqueta("%", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
            panelDescuentos.add(c);
            panelDescuentos.add(campo);
            checksDescuento.add(c);
            txtPorcentajes.add(p);
        }
        panelDescuentos.revalidate();
    }

    /** Marca (o desmarca) el descuento de la posición i y escribe su porcentaje. */
    public void mostrarDescuento(int i, boolean aplica, String porcentaje) {
        checksDescuento.get(i).setSelected(aplica);
        txtPorcentajes.get(i).setEnabled(aplica);
        txtPorcentajes.get(i).setText(porcentaje);
    }

    /** Deja el formulario como para un convenio nuevo. */
    public void limpiarFormulario() {
        tabla.clearSelection();
        lblTitulo.setText("Nuevo convenio");
        txtNombre.setText("");
        txtInicio.setFecha(LocalDate.now());
        txtFin.setFecha(LocalDate.now().plusYears(1));
        txtBeneficios.setText("");
        for (int i = 0; i < checksDescuento.size(); i++) {
            mostrarDescuento(i, false, "");
        }
        aviso.ocultar();
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JTable getTabla() {
        return tabla;
    }

    public Boton getBtnNuevo() {
        return btnNuevo;
    }

    public JLabel getLblTitulo() {
        return lblTitulo;
    }

    public JComboBox<ItemCatalogo> getCboEmpresa() {
        return cboEmpresa;
    }

    public JTextField getTxtNombre() {
        return txtNombre;
    }

    public CampoFecha getTxtInicio() {
        return txtInicio;
    }

    public CampoFecha getTxtFin() {
        return txtFin;
    }

    public JTextArea getTxtBeneficios() {
        return txtBeneficios;
    }

    public List<JCheckBox> getChecksDescuento() {
        return checksDescuento;
    }

    public List<JTextField> getTxtPorcentajes() {
        return txtPorcentajes;
    }

    public Aviso getAviso() {
        return aviso;
    }

    public Boton getBtnGuardar() {
        return btnGuardar;
    }
}
