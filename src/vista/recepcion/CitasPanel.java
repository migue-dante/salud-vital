package vista.recepcion;

import modelo.ItemCatalogo;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.BotonHora;
import vista.comun.CampoFecha;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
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
 * Vista de citas (HU-06 a HU-08): agendar a la izquierda y las citas del día con sus acciones a la derecha.
 * Los eventos y la lógica están en controlador.ControladorCitas.
 */
public class CitasPanel extends Pantalla {
    // Agendar
    private final JTextField txtPaciente = new JTextField();
    private final Boton btnBuscar = Boton.oscuro("Buscar");
    private final JLabel lblPaciente = Estilos.ayuda("Busque al paciente por su documento.");
    private final Aviso avisoDeuda = new Aviso();
    private final JComboBox<ItemCatalogo> cboEspecialidad = new JComboBox<>();
    private final CampoFecha txtFecha = new CampoFecha(LocalDate.now().plusDays(1));
    private final JComboBox<String> cboMedico = new JComboBox<>();
    private final JComboBox<ItemCatalogo> cboTipo = new JComboBox<>();
    private final JPanel panelHoras = new JPanel(new GridLayout(0, 4, 6, 6));
    private ButtonGroup grupoHoras = new ButtonGroup();
    private final JLabel lblCosto = Estilos.etiqueta(" ", Font.PLAIN, 13f, Estilos.TEXTO);
    private final Aviso avisoAgendar = new Aviso();
    private final Boton btnAgendar = Boton.primario("Agendar cita");

    // Citas del día
    private final CampoFecha txtDia = new CampoFecha(LocalDate.now());
    private final Boton btnVer = Boton.oscuro("Ver");
    private final DefaultTableModel modelo =
            TablaHelper.modeloSoloLectura("Hora", "Paciente", "Médico", "Tipo de consulta", "Estado");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Boton btnLlegada = Boton.primario("Registrar llegada");
    private final Boton btnNoAsistio = Boton.secundario("Marcar no asistió");
    private final Boton btnCancelar = Boton.peligro("Cancelar cita…");
    private final Aviso avisoDia = new Aviso();

    public CitasPanel() {
        super("Citas", "Agende, cancele o registre la llegada de los pacientes (HU-06 a HU-08).");
        setCuerpo(Estilos.dosColumnas(armarAgendar(), armarDia(), 0.38));
        sinCosto("Busque al paciente para ver el costo.");
        habilitarAcciones(false, false, false);
    }

    // ---------- Armado de la pantalla ----------

    private JComponent armarAgendar() {
        JPanel filaPaciente = new JPanel(new BorderLayout(8, 0));
        filaPaciente.setOpaque(false);
        filaPaciente.add(txtPaciente, BorderLayout.CENTER);
        filaPaciente.add(btnBuscar, BorderLayout.EAST);

        panelHoras.setOpaque(false);
        panelHoras.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblCosto.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        lblCosto.setOpaque(true);
        lblCosto.setBackground(Estilos.FONDO);
        lblCosto.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        lblCosto.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnAgendar);

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.subtitulo("Agendar cita"));
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(Estilos.campo("Documento del paciente", filaPaciente));
        tarjeta.add(lblPaciente);
        tarjeta.add(Box.createVerticalStrut(6));
        tarjeta.add(avisoDeuda);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(Estilos.rejilla(2,
                Estilos.campo("Especialidad", cboEspecialidad),
                Estilos.campo("Fecha", txtFecha)));
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(Estilos.campo("Médico", cboMedico));
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(Estilos.campo("Tipo de consulta", cboTipo));
        tarjeta.add(Estilos.seccion("Horas disponibles"));
        tarjeta.add(panelHoras);
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(lblCosto);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(avisoAgendar);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(botones);

        JScrollPane scroll = Estilos.scrollVertical(tarjeta);
        return scroll;
    }

    private JComponent armarDia() {
        JPanel filtro = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filtro.setOpaque(false);
        filtro.add(Estilos.etiqueta("Día", Font.BOLD, 12f, Estilos.TEXTO));
        filtro.add(txtDia);
        filtro.add(btnVer);

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.add(Estilos.subtitulo("Citas del día"), BorderLayout.WEST);
        cabecera.add(filtro, BorderLayout.EAST);

        TablaHelper.columnaChip(tabla, 4);
        TablaHelper.anchos(tabla, 9, 30, 25, 20, 16);
        TablaHelper.minimo(tabla, 0, 62);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(btnLlegada);
        acciones.add(btnNoAsistio);
        acciones.add(btnCancelar);

        JPanel abajo = new JPanel();
        abajo.setLayout(new javax.swing.BoxLayout(abajo, javax.swing.BoxLayout.Y_AXIS));
        abajo.setOpaque(false);
        acciones.setAlignmentX(Component.LEFT_ALIGNMENT);
        abajo.add(acciones);
        abajo.add(Box.createVerticalStrut(8));
        abajo.add(avisoDia);
        abajo.add(Estilos.ayuda("Solo las citas programadas se pueden cancelar, marcar como llegada o como "
                + "no asistió. Finalizada, cancelada y no asistió son estados finales."));

        JPanel derecha = new JPanel(new BorderLayout(0, 12));
        derecha.setOpaque(false);
        derecha.add(cabecera, BorderLayout.NORTH);
        derecha.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        derecha.add(abajo, BorderLayout.SOUTH);
        return derecha;
    }

    // ---------- Lo que el controlador le pide a la vista ----------

    /**
     * Un botón por hora libre del médico elegido; solo uno queda marcado.
     * Devuelve los botones en el mismo orden de las horas, para que el controlador los escuche.
     */
    public List<BotonHora> mostrarHoras(List<String> horas) {
        panelHoras.removeAll();
        grupoHoras = new ButtonGroup();
        List<BotonHora> creados = new ArrayList<>();
        for (String hora : horas) {
            BotonHora b = new BotonHora(hora);
            grupoHoras.add(b);
            panelHoras.add(b);
            creados.add(b);
        }
        if (horas.isEmpty()) {
            panelHoras.add(Estilos.etiqueta("Sin horas libres", Font.PLAIN, 12f, Estilos.TEXTO_SUAVE));
        }
        panelHoras.revalidate();
        panelHoras.repaint();
        return creados;
    }

    /** El botón Agendar dice la hora elegida; con null vuelve al texto normal. */
    public void setHoraElegida(String hora) {
        btnAgendar.setText(hora == null ? "Agendar cita" : "Agendar cita · " + hora);
    }

    /** Muestra el costo (texto en HTML para poner el total en negrilla). */
    public void mostrarCosto(String html) {
        lblCosto.setForeground(Estilos.TEXTO);
        lblCosto.setText(html);
    }

    /** Texto gris cuando todavía no se puede calcular el costo. */
    public void sinCosto(String texto) {
        lblCosto.setForeground(Estilos.TEXTO_SUAVE);
        lblCosto.setText(texto);
    }

    public void habilitarAcciones(boolean llegada, boolean noAsistio, boolean cancelar) {
        btnLlegada.setEnabled(llegada);
        btnNoAsistio.setEnabled(noAsistio);
        btnCancelar.setEnabled(cancelar);
    }

    /** Pide el motivo de la cancelación; devuelve null si el usuario no aceptó. */
    public String pedirMotivo(String pregunta) {
        JTextArea motivo = new JTextArea(3, 30);
        motivo.setLineWrap(true);
        motivo.setWrapStyleWord(true);
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(new JLabel(pregunta), BorderLayout.NORTH);
        panel.add(new JScrollPane(motivo), BorderLayout.CENTER);
        int r = JOptionPane.showConfirmDialog(this, panel, "Cancelar cita",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r != JOptionPane.OK_OPTION) {
            return null;
        }
        return motivo.getText().trim();
    }

    public void setPaciente(String texto) {
        lblPaciente.setText(texto);
    }

    public JTextField getTxtPaciente() {
        return txtPaciente;
    }

    public Boton getBtnBuscar() {
        return btnBuscar;
    }

    public Aviso getAvisoDeuda() {
        return avisoDeuda;
    }

    public JComboBox<ItemCatalogo> getCboEspecialidad() {
        return cboEspecialidad;
    }

    public CampoFecha getTxtFecha() {
        return txtFecha;
    }

    public JComboBox<String> getCboMedico() {
        return cboMedico;
    }

    public JComboBox<ItemCatalogo> getCboTipo() {
        return cboTipo;
    }

    public Aviso getAvisoAgendar() {
        return avisoAgendar;
    }

    public Boton getBtnAgendar() {
        return btnAgendar;
    }

    public CampoFecha getTxtDia() {
        return txtDia;
    }

    public Boton getBtnVer() {
        return btnVer;
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JTable getTabla() {
        return tabla;
    }

    public Boton getBtnLlegada() {
        return btnLlegada;
    }

    public Boton getBtnNoAsistio() {
        return btnNoAsistio;
    }

    public Boton getBtnCancelar() {
        return btnCancelar;
    }

    public Aviso getAvisoDia() {
        return avisoDia;
    }
}
