package vista.recepcion;

import modelo.AtencionActiva;
import modelo.ItemCatalogo;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Chip;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.Segmentado;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * Vista de atención y caja (HU-10 a HU-12 y HU-25): cargar servicios, cerrar la atención, cobrar o dejar la deuda.
 * Los eventos y la lógica están en controlador.ControladorAtencion.
 */
public class AtencionPanel extends Pantalla {

    // Encabezado
    private final JComboBox<AtencionActiva> cboAtencion = new JComboBox<>();
    private final JLabel lblPaciente = Estilos.etiqueta("Sin atenciones abiertas", Font.BOLD, 16f, Estilos.AZUL);
    private final JLabel lblConsulta = dato();
    private final JLabel lblMedico = dato();
    private final JLabel lblInicio = Estilos.etiqueta(" ", Font.PLAIN, 12f, Estilos.TEXTO_SUAVE);
    private final Chip chipCategoria = new Chip();

    // Servicios
    private final JComboBox<ItemCatalogo> cboServicio = new JComboBox<>();
    private final JSpinner spnCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
    private final Boton btnAgregar = Boton.oscuro("Agregar");
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Servicio", "Cant.", "Precio", "Subtotal");
    private final JLabel lblTotalServicios = Estilos.etiqueta(" ", Font.BOLD, 13f, Estilos.TEXTO);
    private final JTextField txtFin = new JTextField(5);
    private final Boton btnFin = Boton.oscuro("Registrar fin de la atención");
    private final Aviso avisoServicios = new Aviso();

    // Cobro
    private final JLabel lblConsultaTexto = Estilos.etiqueta("Consulta", Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblConsultaValor = derecha(Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblDescuentoTexto = Estilos.etiqueta("Descuento", Font.PLAIN, 13f, new Color(0x05595C));
    private final JLabel lblDescuentoValor = derecha(Font.PLAIN, 13f, new Color(0x05595C));
    private final JLabel lblServiciosValor = derecha(Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblTotal = derecha(Font.BOLD, 24f, Estilos.AZUL);
    private final Segmentado segMetodo = new Segmentado("Efectivo", "Tarjeta", "Transferencia");
    private final Boton btnPagar = Boton.primario("Pagar ahora");
    private final Boton btnPendiente = Boton.secundario("Dejar pendiente");
    private final Aviso avisoCobro = new Aviso();
    private final Boton btnDeuda = Boton.secundario("Cobrar una deuda anterior…");

    // Ventana para cobrar una deuda anterior (HU-12 caso 2)
    private final JComboBox<String> cboFacturaDeuda = new JComboBox<>();
    private final JComboBox<String> cboMetodoDeuda = new JComboBox<>(new String[]{"efectivo", "tarjeta", "transferencia"});

    public AtencionPanel() {
        super("Atención y caja", "Cargue los servicios de la atención, registre la hora de fin y cobre (HU-10 a HU-12 y HU-25).");
        JPanel cuerpo = new JPanel(new BorderLayout(0, 18));
        cuerpo.setOpaque(false);
        cuerpo.add(armarEncabezado(), BorderLayout.NORTH);
        cuerpo.add(Estilos.dosColumnas(armarServicios(), armarCobro(), 0.6), BorderLayout.CENTER);
        setCuerpo(cuerpo);
    }

    private static JLabel dato() {
        return Estilos.etiqueta(" ", Font.PLAIN, 13f, Estilos.TEXTO);
    }

    private static JLabel derecha(int estilo, float tamano, Color color) {
        JLabel l = Estilos.etiqueta(" ", estilo, tamano, color);
        l.setHorizontalAlignment(JLabel.RIGHT);
        return l;
    }

    private static JPanel fila(JLabel texto, JLabel valor) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.add(texto, BorderLayout.CENTER);
        p.add(valor, BorderLayout.EAST);
        return p;
    }

    private static JComponent par(String rotulo, JComponent valor) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.add(Estilos.etiqueta(rotulo, Font.PLAIN, 12f, Estilos.TEXTO_SUAVE));
        p.add(valor);
        return p;
    }

    // ---------- Armado ----------

    private JComponent armarEncabezado() {
        JPanel nombre = new JPanel();
        nombre.setLayout(new BoxLayout(nombre, BoxLayout.Y_AXIS));
        nombre.setOpaque(false);
        JPanel conChip = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));   // nombre y categoría en una línea
        conChip.setOpaque(false);
        conChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        conChip.add(lblPaciente);
        conChip.add(Box.createHorizontalStrut(10));
        conChip.add(chipCategoria);
        nombre.add(Estilos.etiqueta("ATENCIÓN EN CURSO", Font.BOLD, 11f, Estilos.TURQUESA_TEXTO));
        nombre.add(conChip);
        nombre.add(lblInicio);

        JPanel datos = new JPanel(new FlowLayout(FlowLayout.LEFT, 28, 0));
        datos.setOpaque(false);
        datos.add(nombre);
        datos.add(par("Consulta", lblConsulta));
        datos.add(par("Médico", lblMedico));

        JPanel selector = new JPanel(new BorderLayout());
        selector.setOpaque(false);
        selector.add(Estilos.campo("Cambiar de atención", cboAtencion), BorderLayout.NORTH);
        cboAtencion.setPreferredSize(new Dimension(220, 30));

        JPanel tarjeta = new JPanel(new BorderLayout(16, 0));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(Estilos.bordeTarjeta(14));
        tarjeta.add(datos, BorderLayout.CENTER);
        tarjeta.add(selector, BorderLayout.EAST);
        return tarjeta;
    }

    private JComponent armarServicios() {
        JPanel barra = new JPanel(new BorderLayout(10, 0));
        barra.setBackground(Color.WHITE);
        barra.setBorder(Estilos.bordeTarjeta(12));
        JPanel campos = new JPanel(new BorderLayout(10, 0));
        campos.setOpaque(false);
        campos.add(Estilos.campo("Servicio", cboServicio), BorderLayout.CENTER);
        campos.add(Estilos.campo("Cantidad", spnCantidad), BorderLayout.EAST);
        JPanel boton = new JPanel(new BorderLayout());
        boton.setOpaque(false);
        boton.add(btnAgregar, BorderLayout.SOUTH);
        barra.add(campos, BorderLayout.CENTER);
        barra.add(boton, BorderLayout.EAST);

        JTable tabla = TablaHelper.tabla(modelo);
        TablaHelper.columnaDerecha(tabla, 1);
        TablaHelper.columnaDerecha(tabla, 2);
        TablaHelper.columnaDerecha(tabla, 3);
        TablaHelper.anchos(tabla, 40, 14, 22, 24);
        TablaHelper.minimo(tabla, 1, 58);

        JPanel tablaConTotal = new JPanel(new BorderLayout(0, 6));
        tablaConTotal.setOpaque(false);
        tablaConTotal.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        lblTotalServicios.setHorizontalAlignment(JLabel.RIGHT);
        tablaConTotal.add(lblTotalServicios, BorderLayout.SOUTH);

        JPanel hora = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        hora.setOpaque(false);
        hora.add(Estilos.etiqueta("Hora de fin (HH:mm)", Font.BOLD, 12f, Estilos.TEXTO));
        hora.add(txtFin);
        JPanel fin = new JPanel(new BorderLayout(10, 0));       // el botón nunca se corta
        fin.setBackground(Color.WHITE);
        fin.setBorder(Estilos.bordeTarjeta(12));
        fin.add(hora, BorderLayout.CENTER);
        fin.add(btnFin, BorderLayout.EAST);

        JPanel abajo = new JPanel();
        abajo.setLayout(new BoxLayout(abajo, BoxLayout.Y_AXIS));
        abajo.setOpaque(false);
        fin.setAlignmentX(Component.LEFT_ALIGNMENT);
        abajo.add(fin);
        abajo.add(Box.createVerticalStrut(8));
        abajo.add(avisoServicios);

        JPanel arriba = new JPanel(new BorderLayout(0, 10));
        arriba.setOpaque(false);
        arriba.add(Estilos.subtitulo("Servicios adicionales"), BorderLayout.NORTH);
        arriba.add(barra, BorderLayout.CENTER);

        JPanel izquierda = new JPanel(new BorderLayout(0, 12));
        izquierda.setOpaque(false);
        izquierda.add(arriba, BorderLayout.NORTH);
        izquierda.add(tablaConTotal, BorderLayout.CENTER);
        izquierda.add(abajo, BorderLayout.SOUTH);
        return izquierda;
    }

    private JComponent armarCobro() {
        JPanel desglose = new JPanel(new GridLayout(0, 1, 0, 8));    // una fila por concepto: texto | valor
        desglose.setOpaque(false);
        desglose.setAlignmentX(Component.LEFT_ALIGNMENT);
        desglose.add(fila(lblConsultaTexto, lblConsultaValor));
        desglose.add(fila(lblDescuentoTexto, lblDescuentoValor));
        desglose.add(fila(Estilos.etiqueta("Servicios adicionales", Font.PLAIN, 13f, Estilos.TEXTO), lblServiciosValor));
        JPanel total = fila(Estilos.etiqueta("Total a pagar", Font.BOLD, 14f, Estilos.TEXTO), lblTotal);
        total.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Estilos.BORDE),
                BorderFactory.createEmptyBorder(8, 0, 0, 0)));
        total.setAlignmentX(Component.LEFT_ALIGNMENT);
        desglose.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        total.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        for (Boton b : new Boton[]{btnPagar, btnPendiente}) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        }
        btnDeuda.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.subtitulo("Resumen de pago"));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(desglose);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(total);
        tarjeta.add(Estilos.seccion("Método de pago"));
        tarjeta.add(segMetodo);
        tarjeta.add(Box.createVerticalStrut(16));
        tarjeta.add(btnPagar);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(btnPendiente);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(avisoCobro);
        tarjeta.add(Estilos.ayuda("Si se deja pendiente, queda como deuda del paciente y aparece como alerta "
                + "al agendar su próxima cita."));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(btnDeuda);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(tarjeta, BorderLayout.NORTH);
        return derecha;
    }

    // ---------- Lo que el controlador le pide a la vista ----------

    /** Encabezado de la atención elegida; horaFin va al campo "Hora de fin". */
    public void mostrarAtencion(String paciente, String consulta, String medico, String inicio, String categoria,
                                String horaFin) {
        lblPaciente.setText(paciente);
        lblConsulta.setText(consulta);
        lblMedico.setText(medico);
        lblInicio.setText(inicio);
        chipCategoria.setTexto(categoria);
        txtFin.setText(horaFin);
    }

    /** Pantalla vacía cuando no hay atenciones abiertas. */
    public void sinAtencion() {
        lblPaciente.setText("Sin atenciones abiertas");
        for (JLabel l : new JLabel[]{lblConsulta, lblMedico, lblInicio}) {
            l.setText(" ");
        }
        chipCategoria.setTexto("—");
        modelo.setRowCount(0);
    }

    /** Agregar servicios y registrar el fin solo sirven con una atención abierta. */
    public void habilitarCargos(boolean habilitar) {
        btnAgregar.setEnabled(habilitar);
        btnFin.setEnabled(habilitar);
    }

    /** Pagar y dejar pendiente solo sirven con la atención cerrada (HU-11 caso 4). */
    public void habilitarCobro(boolean habilitar) {
        btnPagar.setEnabled(habilitar);
        btnPendiente.setEnabled(habilitar);
    }

    public void setTotalServicios(String texto) {
        lblTotalServicios.setText(texto);
    }

    /** Resumen de pago: consulta, descuento, servicios y total. */
    public void mostrarCobro(String consulta, String valorConsulta, String textoDescuento, String valorDescuento,
                             String servicios, String total) {
        lblConsultaTexto.setText(consulta);
        lblConsultaValor.setText(valorConsulta);
        lblDescuentoTexto.setText(textoDescuento);
        lblDescuentoValor.setText(valorDescuento);
        lblServiciosValor.setText(servicios);
        lblTotal.setText(total);
        btnPagar.setText("Pagar ahora · " + total);
    }

    /** Pide el documento para cobrar una deuda; null si el usuario cerró la ventana. */
    public String pedirDocumento() {
        return JOptionPane.showInputDialog(this, "Documento del paciente:", "Cobrar una deuda",
                JOptionPane.QUESTION_MESSAGE);
    }

    public void mostrarMensaje(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje);
    }

    /**
     * Muestra las deudas del paciente para elegir cuál paga y con qué método.
     * Devuelve true si el usuario aceptó; lo elegido se lee con getCboFacturaDeuda y getCboMetodoDeuda.
     */
    public boolean confirmarPagoDeuda(String paciente, List<String> facturas) {
        cboFacturaDeuda.removeAllItems();
        for (String f : facturas) {
            cboFacturaDeuda.addItem(f);
        }
        cboMetodoDeuda.setSelectedIndex(0);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Deudas de " + paciente + ":"));
        form.add(cboFacturaDeuda);
        form.add(new JLabel("Método de pago:"));
        form.add(cboMetodoDeuda);
        int r = JOptionPane.showConfirmDialog(this, form, "Registrar pago", JOptionPane.OK_CANCEL_OPTION);
        return r == JOptionPane.OK_OPTION;
    }

    public JComboBox<AtencionActiva> getCboAtencion() {
        return cboAtencion;
    }

    public JComboBox<ItemCatalogo> getCboServicio() {
        return cboServicio;
    }

    public JSpinner getSpnCantidad() {
        return spnCantidad;
    }

    public Boton getBtnAgregar() {
        return btnAgregar;
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JTextField getTxtFin() {
        return txtFin;
    }

    public Boton getBtnFin() {
        return btnFin;
    }

    public Aviso getAvisoServicios() {
        return avisoServicios;
    }

    public Segmentado getSegMetodo() {
        return segMetodo;
    }

    public Boton getBtnPagar() {
        return btnPagar;
    }

    public Boton getBtnPendiente() {
        return btnPendiente;
    }

    public Aviso getAvisoCobro() {
        return avisoCobro;
    }

    public Boton getBtnDeuda() {
        return btnDeuda;
    }

    public JComboBox<String> getCboFacturaDeuda() {
        return cboFacturaDeuda;
    }

    public JComboBox<String> getCboMetodoDeuda() {
        return cboMetodoDeuda;
    }
}
