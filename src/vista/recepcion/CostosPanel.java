package vista.recepcion;

import modelo.ItemCatalogo;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Chip;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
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
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Vista de costos y descuentos (HU-03) y cálculo del costo total para un paciente (HU-04).
 * Los eventos y la lógica están en controlador.ControladorCostos.
 */
public class CostosPanel extends Pantalla {

    private final DefaultTableModel modeloTipos = TablaHelper.modeloSoloLectura("Tipo de consulta", "Costo vigente");
    private final DefaultTableModel modeloConvenios =
            TablaHelper.modeloSoloLectura("Convenio", "Descuento", "Aplica a", "Vence", "Estado");

    private final JTextField txtDocumento = new JTextField();
    private final Boton btnBuscar = Boton.oscuro("Buscar");
    private final JComboBox<ItemCatalogo> cboTipo = new JComboBox<>();
    private final JPanel panelPaciente = new JPanel(new BorderLayout(10, 0));
    private final JLabel lblPaciente = Estilos.etiqueta(" ", Font.BOLD, 14f, Estilos.TEXTO);
    private final Chip chipCategoria = new Chip();
    private final JLabel lblBase = valor();
    private final JLabel lblDescuentoTexto = Estilos.etiqueta("Descuento", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE);
    private final JLabel lblDescuento = valor();
    private final JLabel lblTotal = Estilos.etiqueta(" ", Font.BOLD, 22f, Estilos.AZUL);
    private final JPanel panelDesglose = new JPanel(new GridLayout(3, 2, 8, 8));
    private final Aviso aviso = new Aviso();
    private final Boton btnIrAPacientes = Boton.secundario("Ir a Pacientes");

    public CostosPanel() {
        super("Costos y descuentos", "Consulte tarifas y convenios, y calcule lo que paga un paciente (HU-03 y HU-04).");
        setCuerpo(Estilos.dosColumnas(armarTablas(), armarCalculadora(), 0.62));
    }

    private JComponent armarTablas() {
        JTable tablaTipos = TablaHelper.tabla(modeloTipos);
        TablaHelper.columnaDerecha(tablaTipos, 1);
        JTable tablaConvenios = TablaHelper.tabla(modeloConvenios);
        TablaHelper.columnaChip(tablaConvenios, 4);
        TablaHelper.anchos(tablaConvenios, 27, 14, 25, 16, 18);
        TablaHelper.minimo(tablaConvenios, 1, 84);
        TablaHelper.minimo(tablaConvenios, 3, 88);

        JScrollPane scrollTipos = TablaHelper.conScroll(tablaTipos);
        scrollTipos.setPreferredSize(new Dimension(300, 36 + 5 * 35));   // encabezado + unas 5 filas
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setOpaque(false);
        p.add(conTitulo("Costo por tipo de consulta", scrollTipos, null), BorderLayout.NORTH);
        p.add(conTitulo("Descuentos por convenio", TablaHelper.conScroll(tablaConvenios),
                "Un convenio vencido sigue en la lista, pero su descuento ya no se aplica (HU-03 caso 3)."),
                BorderLayout.CENTER);
        return p;
    }

    private static JComponent conTitulo(String titulo, JComponent contenido, String ayuda) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(Estilos.subtitulo(titulo), BorderLayout.NORTH);
        p.add(contenido, BorderLayout.CENTER);
        if (ayuda != null) {
            p.add(Estilos.ayuda(ayuda), BorderLayout.SOUTH);
        }
        return p;
    }

    private JComponent armarCalculadora() {
        btnIrAPacientes.setVisible(false);

        JPanel filaDoc = new JPanel(new BorderLayout(8, 0));
        filaDoc.setOpaque(false);
        filaDoc.add(txtDocumento, BorderLayout.CENTER);
        filaDoc.add(btnBuscar, BorderLayout.EAST);

        panelPaciente.setBackground(Color.WHITE);
        panelPaciente.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilos.BORDE, 1, true),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JPanel chip = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        chip.setOpaque(false);
        chip.add(chipCategoria);
        panelPaciente.add(lblPaciente, BorderLayout.CENTER);
        panelPaciente.add(chip, BorderLayout.EAST);
        panelPaciente.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelPaciente.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        panelPaciente.setVisible(false);

        panelDesglose.setBackground(Estilos.FONDO);
        panelDesglose.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        panelDesglose.add(Estilos.etiqueta("Costo base", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
        panelDesglose.add(lblBase);
        panelDesglose.add(lblDescuentoTexto);
        panelDesglose.add(lblDescuento);
        panelDesglose.add(Estilos.etiqueta("Total a pagar", Font.BOLD, 14f, Estilos.TEXTO));
        lblTotal.setHorizontalAlignment(JLabel.RIGHT);
        panelDesglose.add(lblTotal);
        panelDesglose.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelDesglose.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        panelDesglose.setVisible(false);

        btnIrAPacientes.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.subtitulo("Calcular costo total"));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(Estilos.campo("Documento del paciente", filaDoc));
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(Estilos.campo("Tipo de consulta", cboTipo));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(panelPaciente);
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(panelDesglose);
        tarjeta.add(aviso);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(btnIrAPacientes);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(tarjeta, BorderLayout.NORTH);
        return derecha;
    }

    private static JLabel valor() {
        JLabel l = Estilos.etiqueta(" ", Font.PLAIN, 13f, Estilos.TEXTO);
        l.setHorizontalAlignment(JLabel.RIGHT);
        return l;
    }

    /** Muestra el nombre y la categoría del paciente encontrado. */
    public void mostrarPaciente(String nombre, String categoria) {
        lblPaciente.setText(nombre);
        chipCategoria.setTexto(categoria);
        panelPaciente.setVisible(true);
        btnIrAPacientes.setVisible(false);
    }

    /** Esconde el paciente y el desglose; con irAPacientes muestra el botón para registrarlo (HU-04 caso 3). */
    public void ocultarPaciente(boolean irAPacientes) {
        panelPaciente.setVisible(false);
        panelDesglose.setVisible(false);
        btnIrAPacientes.setVisible(irAPacientes);
    }

    /** Muestra base, descuento y total (HU-04 casos 1 y 2). */
    public void mostrarCosto(String base, String textoDescuento, String descuento, boolean hayDescuento, String total) {
        lblBase.setText(base);
        lblDescuentoTexto.setText(textoDescuento);
        lblDescuento.setText(descuento);
        lblDescuento.setForeground(hayDescuento ? new Color(0x05595C) : Estilos.TEXTO_SUAVE);
        lblTotal.setText(total);
        panelDesglose.setVisible(true);
        revalidate();
    }

    public DefaultTableModel getModeloTipos() {
        return modeloTipos;
    }

    public DefaultTableModel getModeloConvenios() {
        return modeloConvenios;
    }

    public JTextField getTxtDocumento() {
        return txtDocumento;
    }

    public Boton getBtnBuscar() {
        return btnBuscar;
    }

    public JComboBox<ItemCatalogo> getCboTipo() {
        return cboTipo;
    }

    public Boton getBtnIrAPacientes() {
        return btnIrAPacientes;
    }

    public Aviso getAviso() {
        return aviso;
    }
}
