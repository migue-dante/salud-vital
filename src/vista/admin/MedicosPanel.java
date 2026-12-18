package vista.admin;

import modelo.HorarioMedico;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.TablaHelper;

import javax.swing.Box;
import javax.swing.DefaultCellEditor;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista de médicos y horarios (HU-16): lista a la izquierda y ficha del médico a la derecha.
 * Los eventos y la lógica están en controlador.ControladorMedicos.
 */
public class MedicosPanel extends Pantalla {
    public static final String SIN_SUPERVISOR = "Sin supervisor";

    private final DefaultTableModel modeloLista =
            TablaHelper.modeloSoloLectura("Nombre", "Registro", "Especialidades", "Estado");
    private final JTable tablaLista = TablaHelper.tabla(modeloLista);
    private final Boton btnNuevo = Boton.secundario("+ Nuevo médico");

    private final JLabel lblTitulo = Estilos.subtitulo("Nuevo médico");
    private final JComboBox<String> cboTipoDoc = new JComboBox<>(new String[]{"CC", "CE", "PA"});
    private final JTextField txtDocumento = new JTextField();
    private final JTextField txtNombres = new JTextField();
    private final JTextField txtApellidos = new JTextField();
    private final JTextField txtRegistro = new JTextField();
    private final JTextField txtExperiencia = new JTextField();
    private final JPanel panelEspecialidades = new JPanel(new GridLayout(0, 1, 0, 4));
    private final List<JCheckBox> checksEspecialidad = new ArrayList<>();   // una casilla por especialidad
    private final JComboBox<Object> cboSupervisor = new JComboBox<>();

    // Horario: tabla editable (día, desde, hasta). El día se elige de una lista.
    private final DefaultTableModel modeloHorario = new DefaultTableModel(new String[]{"Día", "Desde", "Hasta"}, 0);
    private final JTable tablaHorario = TablaHelper.tabla(modeloHorario);
    private final Boton btnFranja = Boton.secundario("+ Agregar franja");
    private final Boton btnQuitar = Boton.secundario("Quitar franja");

    private final Aviso aviso = new Aviso();
    private final Boton btnGuardar = Boton.primario("Guardar médico");
    private final Boton btnActivo = Boton.peligro("Desactivar");

    public MedicosPanel() {
        super("Médicos", "Registre médicos con sus especialidades, supervisor y horario semanal (HU-16).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarFicha(), 0.5));
    }

    private JComponent armarLista() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(Estilos.subtitulo("Médicos registrados"), BorderLayout.WEST);
        barra.add(btnNuevo, BorderLayout.EAST);

        TablaHelper.columnaChip(tablaLista, 3);
        TablaHelper.anchos(tablaLista, 36, 18, 30, 16);
        TablaHelper.minimo(tablaLista, 1, 84);

        JPanel izquierda = new JPanel(new BorderLayout(0, 12));
        izquierda.setOpaque(false);
        izquierda.add(barra, BorderLayout.NORTH);
        izquierda.add(TablaHelper.conScroll(tablaLista), BorderLayout.CENTER);
        izquierda.add(Estilos.ayuda("Un médico no se borra: se desactiva, para no perder sus citas y su historial."),
                BorderLayout.SOUTH);
        return izquierda;
    }

    private JComponent armarFicha() {
        panelEspecialidades.setOpaque(false);
        JPanel supervisor = new JPanel(new BorderLayout());
        supervisor.setOpaque(false);
        supervisor.add(cboSupervisor, BorderLayout.NORTH);

        JComboBox<String> dias = new JComboBox<>();
        for (DayOfWeek d : DayOfWeek.values()) {
            dias.addItem(HorarioMedico.nombreDia(d));
        }
        tablaHorario.getColumnModel().getColumn(0).setCellEditor(new DefaultCellEditor(dias));
        tablaHorario.setRowSorter(null);                  // editable: filas de la vista = filas del modelo
        tablaHorario.setRowHeight(30);
        tablaHorario.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        JScrollPane scrollHorario = TablaHelper.conScroll(tablaHorario);
        scrollHorario.setPreferredSize(new Dimension(300, 150));
        scrollHorario.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel botonesHorario = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botonesHorario.setOpaque(false);
        botonesHorario.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonesHorario.add(btnFranja);
        botonesHorario.add(btnQuitar);

        btnActivo.setVisible(false);
        JPanel botones = new JPanel(new BorderLayout());
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnActivo, BorderLayout.WEST);
        botones.add(btnGuardar, BorderLayout.EAST);

        JPanel ficha = Estilos.tarjetaVertical();
        ficha.add(lblTitulo);
        ficha.add(Estilos.seccion("Datos"));
        ficha.add(Estilos.rejilla(2,
                Estilos.campo("Tipo de documento", cboTipoDoc),
                Estilos.campo("Número de documento", txtDocumento),
                Estilos.campo("Nombres", txtNombres),
                Estilos.campo("Apellidos", txtApellidos),
                Estilos.campo("Registro médico", txtRegistro),
                Estilos.campo("Años de experiencia", txtExperiencia)));
        JPanel espYSup = Estilos.rejilla(2,
                conRotulo("Especialidades", panelEspecialidades),
                conRotulo("Supervisor (opcional)", supervisor));
        ficha.add(espYSup);
        ficha.add(Estilos.seccion("Horario semanal"));
        ficha.add(scrollHorario);
        ficha.add(Box.createVerticalStrut(8));
        ficha.add(botonesHorario);
        ficha.add(Box.createVerticalStrut(12));
        ficha.add(aviso);
        ficha.add(Box.createVerticalStrut(12));
        ficha.add(botones);

        JScrollPane scroll = Estilos.scrollVertical(ficha);
        return scroll;
    }

    private static JComponent conRotulo(String rotulo, JComponent contenido) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(Estilos.seccion(rotulo), BorderLayout.NORTH);
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    /** Arma una casilla por especialidad, en el mismo orden de la lista. */
    public void armarEspecialidades(List<String> especialidades) {
        panelEspecialidades.removeAll();
        checksEspecialidad.clear();
        for (String nombre : especialidades) {
            JCheckBox c = new JCheckBox(nombre);
            c.setOpaque(false);
            checksEspecialidad.add(c);
            panelEspecialidades.add(c);
        }
        panelEspecialidades.revalidate();
    }

    /** Agrega una franja de ejemplo al horario para que el usuario la edite. */
    public void agregarFranja() {
        modeloHorario.addRow(new Object[]{"Lunes", "08:00", "12:00"});
    }

    public void quitarFranjaElegida() {
        int fila = tablaHorario.getSelectedRow();
        if (fila >= 0) {
            modeloHorario.removeRow(fila);
        }
    }

    /** Termina la edición de la celda que el usuario dejó abierta, para leer su último valor. */
    public void terminarEdicionHorario() {
        if (tablaHorario.isEditing()) {
            tablaHorario.getCellEditor().stopCellEditing();
        }
    }

    /** Muestra el botón Activar/Desactivar según el estado del médico abierto. */
    public void mostrarEstado(boolean activo) {
        btnActivo.setText(activo ? "Desactivar" : "Activar");
        btnActivo.setVisible(true);
    }

    /** Deja la ficha en blanco para un médico nuevo (las especialidades quedan sin marcar). */
    public void limpiarFicha() {
        tablaLista.clearSelection();
        lblTitulo.setText("Nuevo médico");
        for (JTextField t : new JTextField[]{txtDocumento, txtNombres, txtApellidos, txtRegistro, txtExperiencia}) {
            t.setText("");
        }
        for (JCheckBox c : checksEspecialidad) {
            c.setSelected(false);
        }
        modeloHorario.setRowCount(0);
        btnActivo.setVisible(false);
        aviso.ocultar();
    }

    /** Pregunta Sí/No; true si el usuario dijo Sí. */
    public boolean confirmar(String mensaje, String titulo) {
        int r = JOptionPane.showConfirmDialog(this, mensaje, titulo, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        return r == JOptionPane.YES_OPTION;
    }

    public DefaultTableModel getModeloLista() {
        return modeloLista;
    }

    public JTable getTablaLista() {
        return tablaLista;
    }

    public Boton getBtnNuevo() {
        return btnNuevo;
    }

    public JLabel getLblTitulo() {
        return lblTitulo;
    }

    public JComboBox<String> getCboTipoDoc() {
        return cboTipoDoc;
    }

    public JTextField getTxtDocumento() {
        return txtDocumento;
    }

    public JTextField getTxtNombres() {
        return txtNombres;
    }

    public JTextField getTxtApellidos() {
        return txtApellidos;
    }

    public JTextField getTxtRegistro() {
        return txtRegistro;
    }

    public JTextField getTxtExperiencia() {
        return txtExperiencia;
    }

    public List<JCheckBox> getChecksEspecialidad() {
        return checksEspecialidad;
    }

    public JComboBox<Object> getCboSupervisor() {
        return cboSupervisor;
    }

    public DefaultTableModel getModeloHorario() {
        return modeloHorario;
    }

    public Boton getBtnFranja() {
        return btnFranja;
    }

    public Boton getBtnQuitar() {
        return btnQuitar;
    }

    public Aviso getAviso() {
        return aviso;
    }

    public Boton getBtnGuardar() {
        return btnGuardar;
    }

    public Boton getBtnActivo() {
        return btnActivo;
    }
}
