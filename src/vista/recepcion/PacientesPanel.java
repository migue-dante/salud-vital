package vista.recepcion;

import modelo.ConvenioResumen;
import modelo.ItemCatalogo;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.CampoFecha;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.Segmentado;
import vista.comun.TablaHelper;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;

/**
 * Vista de pacientes (HU-05): buscar a la izquierda y registrar o editar a la derecha, como el mockup "Recepción · Pacientes".
 * Los eventos y la lógica están en controlador.ControladorPacientes.
 */
public class PacientesPanel extends Pantalla {
    public static final String AYUDA_CODEUDOR = "Opcional. Debe ser otro paciente ya registrado.";

    // Búsqueda
    private final JTextField txtBuscar = new JTextField();
    private final Boton btnBuscar = Boton.oscuro("Buscar");
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Documento", "Nombre", "Categoría");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final JLabel lblResultado = Estilos.ayuda("Escriba al menos 3 caracteres.");

    // Formulario: identificación y contacto
    private final JLabel lblTitulo = Estilos.subtitulo("Nuevo paciente");
    private final JComboBox<String> cboTipoDoc = new JComboBox<>(new String[]{"CC", "TI", "CE", "PA", "RC"});
    private final JTextField txtDocumento = new JTextField();
    private final JTextField txtPrimerNombre = new JTextField();
    private final JTextField txtSegundoNombre = new JTextField();
    private final JTextField txtPrimerApellido = new JTextField();
    private final JTextField txtSegundoApellido = new JTextField();
    private final JTextField txtNacimiento = new JTextField();
    private final JComboBox<String> cboSexo = new JComboBox<>(new String[]{"Femenino", "Masculino"});
    private final JTextField txtTelefonos = new JTextField();
    private final JTextField txtCorreo = new JTextField();
    private final JTextField txtCalle = new JTextField();
    private final JTextField txtBarrio = new JTextField();
    private final JTextField txtCiudad = new JTextField("Tuluá");

    // Formulario: categoría (cada una pide datos distintos: HU-05 casos 1 y 2)
    private final Segmentado segCategoria = new Segmentado("Afiliado", "Particular", "Convenio");
    private final CardLayout tarjetasCategoria = new CardLayout();
    private final JPanel panelCategoria = new JPanel(tarjetasCategoria);
    private final JComboBox<ItemCatalogo> cboAseguradora = new JComboBox<>();
    private final JTextField txtNumAfiliacion = new JTextField();
    private final CampoFecha txtFechaAfiliacion = new CampoFecha(LocalDate.now());
    private final JComboBox<ConvenioResumen> cboConvenio = new JComboBox<>();

    // Formulario: codeudor opcional (HU-05 caso 5)
    private final JTextField txtCodeudor = new JTextField();
    private final Boton btnCodeudor = Boton.secundario("Buscar");
    private final JLabel lblCodeudor = Estilos.ayuda(AYUDA_CODEUDOR);

    private final Aviso aviso = new Aviso();
    private final Boton btnLimpiar = Boton.secundario("Limpiar");
    private final Boton btnRegistrar = Boton.primario("Registrar paciente");
    private JScrollPane scrollFormulario;

    public PacientesPanel() {
        super("Pacientes", "Busque un paciente para editarlo o registre uno nuevo con su categoría (HU-05).");
        setCuerpo(Estilos.dosColumnas(armarBusqueda(), armarFormulario(), 0.5));
    }

    private JComponent armarBusqueda() {
        JPanel barra = new JPanel(new BorderLayout(8, 0));
        barra.setOpaque(false);
        barra.add(txtBuscar, BorderLayout.CENTER);
        barra.add(btnBuscar, BorderLayout.EAST);

        JPanel buscador = Estilos.tarjetaVertical();
        buscador.add(Estilos.campo("Documento o nombre", barra));
        buscador.add(lblResultado);

        TablaHelper.columnaChip(tabla, 2);
        TablaHelper.anchos(tabla, 26, 50, 24);

        JPanel izquierda = new JPanel(new BorderLayout(0, 14));
        izquierda.setOpaque(false);
        izquierda.add(buscador, BorderLayout.NORTH);
        izquierda.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        izquierda.add(Estilos.ayuda("Para editar un paciente, elíjalo en la lista."), BorderLayout.SOUTH);
        return izquierda;
    }

    private JComponent armarFormulario() {
        txtNacimiento.setToolTipText("Por ejemplo 14/03/1998");

        // Una tarjeta por categoría; el Segmentado decide cuál se ve
        panelCategoria.setOpaque(false);
        panelCategoria.add(Estilos.arriba(Estilos.rejilla(2,
                Estilos.campo("Aseguradora", cboAseguradora),
                Estilos.campo("N.º de afiliación", txtNumAfiliacion),
                Estilos.campo("Fecha de afiliación", txtFechaAfiliacion))), "Afiliado");
        panelCategoria.add(Estilos.arriba(Estilos.ayuda(
                "El particular paga la tarifa completa; no pide datos adicionales.")), "Particular");
        panelCategoria.add(Estilos.arriba(Estilos.campo("Convenio empresarial (solo vigentes)", cboConvenio)), "Convenio");

        JPanel filaCodeudor = new JPanel(new BorderLayout(8, 0));
        filaCodeudor.setOpaque(false);
        filaCodeudor.add(txtCodeudor, BorderLayout.CENTER);
        filaCodeudor.add(btnCodeudor, BorderLayout.EAST);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnLimpiar);
        botones.add(btnRegistrar);

        JPanel form = Estilos.tarjetaVertical();
        form.add(lblTitulo);
        form.add(Estilos.seccion("Identificación y contacto"));
        form.add(Estilos.rejilla(2,
                Estilos.campo("Tipo de documento", cboTipoDoc),
                Estilos.campo("Número de documento", txtDocumento),
                Estilos.campo("Primer nombre", txtPrimerNombre),
                Estilos.campo("Segundo nombre", txtSegundoNombre),
                Estilos.campo("Primer apellido", txtPrimerApellido),
                Estilos.campo("Segundo apellido", txtSegundoApellido),
                Estilos.campo("Nacimiento (DD/MM/AAAA)", txtNacimiento),
                Estilos.campo("Sexo", cboSexo),
                Estilos.campo("Teléfonos (separados por coma)", txtTelefonos),
                Estilos.campo("Correo", txtCorreo)));
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.rejilla(3,
                Estilos.campo("Calle", txtCalle),
                Estilos.campo("Barrio", txtBarrio),
                Estilos.campo("Ciudad", txtCiudad)));
        form.add(Estilos.seccion("Categoría"));
        form.add(segCategoria);
        form.add(Box.createVerticalStrut(10));
        panelCategoria.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(panelCategoria);
        form.add(Estilos.seccion("Codeudor"));
        form.add(Estilos.campo("Documento del codeudor", filaCodeudor));
        form.add(lblCodeudor);
        form.add(Box.createVerticalStrut(12));
        form.add(aviso);
        form.add(Box.createVerticalStrut(12));
        form.add(botones);

        scrollFormulario = Estilos.scrollVertical(form);
        return scrollFormulario;
    }

    /** Muestra los datos que pide la categoría elegida (Afiliado, Particular o Convenio). */
    public void mostrarCategoria(String categoria) {
        tarjetasCategoria.show(panelCategoria, categoria);
    }

    /** El formulario pasa a editar el paciente elegido en la lista. */
    public void mostrarEdicion(String nombre) {
        lblTitulo.setText("Editar: " + nombre);
        btnRegistrar.setText("Guardar cambios");
        btnLimpiar.setText("Cancelar");
        scrollFormulario.getVerticalScrollBar().setValue(0);        // para que se vea el título
    }

    /** Deja el formulario en blanco para un paciente nuevo. */
    public void limpiarCampos() {
        tabla.clearSelection();
        lblTitulo.setText("Nuevo paciente");
        btnRegistrar.setText("Registrar paciente");
        btnLimpiar.setText("Limpiar");
        cboTipoDoc.setSelectedIndex(0);
        cboSexo.setSelectedIndex(0);
        for (JTextField t : new JTextField[]{txtDocumento, txtPrimerNombre, txtSegundoNombre, txtPrimerApellido,
                txtSegundoApellido, txtNacimiento, txtTelefonos, txtCorreo, txtCalle, txtBarrio,
                txtNumAfiliacion, txtCodeudor}) {
            t.setText("");
        }
        txtFechaAfiliacion.setFecha(LocalDate.now());
        txtCiudad.setText("Tuluá");
        lblCodeudor.setText(AYUDA_CODEUDOR);
        segCategoria.setSeleccion(0);
        mostrarCategoria(segCategoria.getTextoSeleccionado());
    }

    public void setResultado(String texto) {
        lblResultado.setText(texto);
    }

    public void setCodeudor(String texto) {
        lblCodeudor.setText(texto);
    }

    public JTextField getTxtBuscar() {
        return txtBuscar;
    }

    public Boton getBtnBuscar() {
        return btnBuscar;
    }

    public JTable getTabla() {
        return tabla;
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JComboBox<String> getCboTipoDoc() {
        return cboTipoDoc;
    }

    public JTextField getTxtDocumento() {
        return txtDocumento;
    }

    public JTextField getTxtPrimerNombre() {
        return txtPrimerNombre;
    }

    public JTextField getTxtSegundoNombre() {
        return txtSegundoNombre;
    }

    public JTextField getTxtPrimerApellido() {
        return txtPrimerApellido;
    }

    public JTextField getTxtSegundoApellido() {
        return txtSegundoApellido;
    }

    public JTextField getTxtNacimiento() {
        return txtNacimiento;
    }

    public JComboBox<String> getCboSexo() {
        return cboSexo;
    }

    public JTextField getTxtTelefonos() {
        return txtTelefonos;
    }

    public JTextField getTxtCorreo() {
        return txtCorreo;
    }

    public JTextField getTxtCalle() {
        return txtCalle;
    }

    public JTextField getTxtBarrio() {
        return txtBarrio;
    }

    public JTextField getTxtCiudad() {
        return txtCiudad;
    }

    public Segmentado getSegCategoria() {
        return segCategoria;
    }

    public JComboBox<ItemCatalogo> getCboAseguradora() {
        return cboAseguradora;
    }

    public JTextField getTxtNumAfiliacion() {
        return txtNumAfiliacion;
    }

    public CampoFecha getTxtFechaAfiliacion() {
        return txtFechaAfiliacion;
    }

    public JComboBox<ConvenioResumen> getCboConvenio() {
        return cboConvenio;
    }

    public JTextField getTxtCodeudor() {
        return txtCodeudor;
    }

    public Boton getBtnCodeudor() {
        return btnCodeudor;
    }

    public Aviso getAviso() {
        return aviso;
    }

    public Boton getBtnLimpiar() {
        return btnLimpiar;
    }

    public Boton getBtnRegistrar() {
        return btnRegistrar;
    }
}
