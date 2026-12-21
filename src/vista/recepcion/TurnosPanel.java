package vista.recepcion;

import modelo.ItemCatalogo;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * Vista de turnos sin cita (HU-09): asignar a la izquierda, turnos de hoy a la derecha.
 * Los eventos y la lógica están en controlador.ControladorTurnos.
 */
public class TurnosPanel extends Pantalla {
    private final JTextField txtPaciente = new JTextField();
    private final Boton btnBuscar = Boton.oscuro("Buscar");
    private final JLabel lblPaciente = Estilos.ayuda("Busque al paciente por su documento.");
    private final JComboBox<ItemCatalogo> cboEspecialidad = new JComboBox<>();
    private final JComboBox<ItemCatalogo> cboTipo = new JComboBox<>();
    private final JPanel panelMedico = new JPanel();
    private final JLabel lblMedico = Estilos.etiqueta(" ", Font.BOLD, 15f, Estilos.TEXTO);
    private final JLabel lblLibre = Estilos.etiqueta(" ", Font.PLAIN, 12f, Estilos.TEXTO_SUAVE);
    private final Aviso aviso = new Aviso();
    private final Boton btnAsignar = Boton.primario("Asignar turno");

    private final DefaultTableModel modelo =
            TablaHelper.modeloSoloLectura("N.º", "Paciente", "Médico", "Tipo", "Llegó", "Estado");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Boton btnPasar = Boton.primario("Pasar a consulta");
    private final Boton btnCancelar = Boton.secundario("Cancelar turno");
    private final JLabel lblConteo = Estilos.etiqueta(" ", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE);
    private final Aviso avisoLista = new Aviso();

    public TurnosPanel() {
        super("Turnos sin cita", "Asigne un turno a quien llega sin cita y páselo a consulta (HU-09).");
        setCuerpo(Estilos.dosColumnas(armarAsignar(), armarLista(), 0.37));
        habilitarAcciones(false);
    }

    private JComponent armarAsignar() {
        JPanel filaPaciente = new JPanel(new BorderLayout(8, 0));
        filaPaciente.setOpaque(false);
        filaPaciente.add(txtPaciente, BorderLayout.CENTER);
        filaPaciente.add(btnBuscar, BorderLayout.EAST);

        // Recuadro turquesa claro con el médico libre, como en el mockup
        panelMedico.setLayout(new BoxLayout(panelMedico, BoxLayout.Y_AXIS));
        panelMedico.setBackground(new Color(0xF0F8F8));
        panelMedico.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xBFE0E0), 1, true),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        panelMedico.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelMedico.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        JLabel rotulo = Estilos.etiqueta("MÉDICO DISPONIBLE AHORA", Font.BOLD, 11f, Estilos.TURQUESA_TEXTO);
        panelMedico.add(rotulo);
        panelMedico.add(lblMedico);
        panelMedico.add(lblLibre);
        panelMedico.setVisible(false);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnAsignar);

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.subtitulo("Asignar turno"));
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(Estilos.campo("Documento del paciente", filaPaciente));
        tarjeta.add(lblPaciente);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(Estilos.campo("Especialidad", cboEspecialidad));
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(Estilos.campo("Tipo de consulta", cboTipo));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(panelMedico);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(aviso);
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(botones);

        JPanel izquierda = new JPanel(new BorderLayout());
        izquierda.setOpaque(false);
        izquierda.add(tarjeta, BorderLayout.NORTH);
        return izquierda;
    }

    private JComponent armarLista() {
        TablaHelper.columnaChip(tabla, 5);
        TablaHelper.anchos(tabla, 4, 28, 24, 24, 6, 14);
        TablaHelper.minimo(tabla, 0, 46);
        TablaHelper.minimo(tabla, 4, 62);

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.add(Estilos.subtitulo("Turnos de hoy"), BorderLayout.WEST);
        cabecera.add(lblConteo, BorderLayout.EAST);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        acciones.setOpaque(false);
        acciones.setAlignmentX(Component.LEFT_ALIGNMENT);
        acciones.add(btnPasar);
        acciones.add(btnCancelar);

        JPanel abajo = new JPanel();
        abajo.setLayout(new BoxLayout(abajo, BoxLayout.Y_AXIS));
        abajo.setOpaque(false);
        abajo.add(acciones);
        abajo.add(Box.createVerticalStrut(8));
        abajo.add(avisoLista);
        abajo.add(Estilos.ayuda("Al pasar a consulta, el turno queda atendido y se abre la atención sin cita "
                + "en Atención y caja (HU-09 caso 3)."));

        JPanel derecha = new JPanel(new BorderLayout(0, 12));
        derecha.setOpaque(false);
        derecha.add(cabecera, BorderLayout.NORTH);
        derecha.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        derecha.add(abajo, BorderLayout.SOUTH);
        return derecha;
    }

    /** Muestra el médico libre ahora, o lo esconde si es null (HU-09 casos 1 y 2). */
    public void mostrarMedicoLibre(String medico, String horaConsulta) {
        boolean hay = medico != null;
        panelMedico.setVisible(hay);
        btnAsignar.setEnabled(hay);
        if (hay) {
            lblMedico.setText(medico);
            lblLibre.setText("Libre a las " + horaConsulta);
        }
        revalidate();
    }

    /** "Pasar a consulta" y "Cancelar turno" solo sirven con un turno en espera elegido. */
    public void habilitarAcciones(boolean habilitar) {
        btnPasar.setEnabled(habilitar);
        btnCancelar.setEnabled(habilitar);
    }

    public void setPaciente(String texto) {
        lblPaciente.setText(texto);
    }

    public void setConteo(String texto) {
        lblConteo.setText(texto);
    }

    public JTextField getTxtPaciente() {
        return txtPaciente;
    }

    public Boton getBtnBuscar() {
        return btnBuscar;
    }

    public JComboBox<ItemCatalogo> getCboEspecialidad() {
        return cboEspecialidad;
    }

    public JComboBox<ItemCatalogo> getCboTipo() {
        return cboTipo;
    }

    public Aviso getAviso() {
        return aviso;
    }

    public Boton getBtnAsignar() {
        return btnAsignar;
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JTable getTabla() {
        return tabla;
    }

    public Boton getBtnPasar() {
        return btnPasar;
    }

    public Boton getBtnCancelar() {
        return btnCancelar;
    }

    public Aviso getAvisoLista() {
        return avisoLista;
    }
}
