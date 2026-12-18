package vista.admin;

import modelo.Catalogo;
import modelo.HorarioMedico;
import modelo.ItemCatalogo;
import modelo.MedicoNuevo;
import modelo.MedicoResumen;
import servicio.CatalogoService;
import servicio.MedicoService;
import util.Formato;
import util.Validador;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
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
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Médicos y horarios (HU-16): lista a la izquierda y ficha del médico a la derecha. */
public class MedicosPanel extends Pantalla {
    private static final String SIN_SUPERVISOR = "Sin supervisor";

    private final MedicoService medicos = new MedicoService();
    private final CatalogoService catalogos = new CatalogoService();

    private final DefaultTableModel modeloLista =
            TablaHelper.modeloSoloLectura("Nombre", "Registro", "Especialidades", "Estado");
    private final JTable tablaLista = TablaHelper.tabla(modeloLista);
    private List<MedicoResumen> lista = new ArrayList<>();

    private final JLabel lblTitulo = Estilos.subtitulo("Nuevo médico");
    private final JComboBox<String> cboTipoDoc = new JComboBox<>(new String[]{"CC", "CE", "PA"});
    private final JTextField txtDocumento = new JTextField();
    private final JTextField txtNombres = new JTextField();
    private final JTextField txtApellidos = new JTextField();
    private final JTextField txtRegistro = new JTextField();
    private final JTextField txtExperiencia = new JTextField();
    private final JPanel panelEspecialidades = new JPanel(new GridLayout(0, 1, 0, 4));
    private final Map<Integer, JCheckBox> checks = new LinkedHashMap<>();
    private final JComboBox<Object> cboSupervisor = new JComboBox<>();

    // Horario: tabla editable (día, desde, hasta). El día se elige de una lista.
    private final DefaultTableModel modeloHorario = new DefaultTableModel(new String[]{"Día", "Desde", "Hasta"}, 0);
    private final JTable tablaHorario = TablaHelper.tabla(modeloHorario);

    private final Aviso aviso = new Aviso();
    private final Boton btnGuardar = Boton.primario("Guardar médico");
    private final Boton btnActivo = Boton.peligro("Desactivar");
    private int idActual = 0;                      // 0 = médico nuevo
    private boolean activoActual = true;

    public MedicosPanel() {
        super("Médicos", "Registre médicos con sus especialidades, supervisor y horario semanal (HU-16).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarFicha(), 0.5));
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    private JComponent armarLista() {
        Boton btnNuevo = Boton.secundario("+ Nuevo médico");
        btnNuevo.addActionListener(e -> limpiar());
        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.add(Estilos.subtitulo("Médicos registrados"), BorderLayout.WEST);
        barra.add(btnNuevo, BorderLayout.EAST);

        TablaHelper.columnaChip(tablaLista, 3);
        TablaHelper.anchos(tablaLista, 36, 18, 30, 16);
        TablaHelper.minimo(tablaLista, 1, 84);
        tablaLista.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                abrirElegido();
            }
        });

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

        Boton btnFranja = Boton.secundario("+ Agregar franja");
        btnFranja.addActionListener(e -> modeloHorario.addRow(new Object[]{"Lunes", "08:00", "12:00"}));
        Boton btnQuitar = Boton.secundario("Quitar franja");
        btnQuitar.addActionListener(e -> {
            int fila = tablaHorario.getSelectedRow();
            if (fila >= 0) {
                modeloHorario.removeRow(fila);
            }
        });
        JPanel botonesHorario = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        botonesHorario.setOpaque(false);
        botonesHorario.setAlignmentX(Component.LEFT_ALIGNMENT);
        botonesHorario.add(btnFranja);
        botonesHorario.add(btnQuitar);

        btnGuardar.addActionListener(e -> guardar());
        btnActivo.addActionListener(e -> cambiarActivo());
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

    // ---------- Datos ----------

    private void cargar() {
        SegundoPlano.ejecutar(this, () -> new Object[]{medicos.listar(), catalogos.listarActivos(Catalogo.ESPECIALIDAD)}, d -> {
            @SuppressWarnings("unchecked") List<MedicoResumen> ms = (List<MedicoResumen>) d[0];
            @SuppressWarnings("unchecked") List<ItemCatalogo> esp = (List<ItemCatalogo>) d[1];
            lista = new ArrayList<>(ms);
            modeloLista.setRowCount(0);
            for (MedicoResumen m : lista) {
                modeloLista.addRow(new Object[]{m.getNombreCompleto(), m.getRegistroMedico(), m.getEspecialidades(),
                        m.isActivo() ? "activo" : "inactivo"});
            }
            panelEspecialidades.removeAll();
            checks.clear();
            for (ItemCatalogo e : esp) {
                JCheckBox c = new JCheckBox(e.getNombre());
                c.setOpaque(false);
                checks.put(e.getId(), c);
                panelEspecialidades.add(c);
            }
            llenarSupervisores();
            panelEspecialidades.revalidate();
        });
    }

    /** Supervisor: cualquier médico activo menos el que se está editando (HU-16 caso 4). */
    private void llenarSupervisores() {
        cboSupervisor.removeAllItems();
        cboSupervisor.addItem(SIN_SUPERVISOR);
        for (MedicoResumen m : lista) {
            if (m.isActivo() && m.getIdPersona() != idActual) {
                cboSupervisor.addItem(m);
            }
        }
    }

    private void abrirElegido() {
        int fila = TablaHelper.filaModelo(tablaLista);
        if (fila < 0) {
            return;
        }
        MedicoResumen elegido = lista.get(fila);
        SegundoPlano.ejecutar(this, () -> medicos.cargar(elegido.getIdPersona()), m -> {
            if (m == null) {
                return;
            }
            idActual = m.getIdPersona();
            activoActual = elegido.isActivo();
            lblTitulo.setText(elegido.getNombreCompleto());
            cboTipoDoc.setSelectedItem(m.getTipoDocumento());
            txtDocumento.setText(m.getNumDocumento());
            txtNombres.setText(m.getNombres());
            txtApellidos.setText(m.getApellidos());
            txtRegistro.setText(m.getRegistroMedico());
            txtExperiencia.setText(String.valueOf(m.getAniosExperiencia()));
            checks.forEach((id, c) -> c.setSelected(m.getIdEspecialidades().contains(id)));
            llenarSupervisores();
            cboSupervisor.setSelectedIndex(0);
            for (int i = 1; i < cboSupervisor.getItemCount(); i++) {
                if (m.getIdSupervisor() != null && ((MedicoResumen) cboSupervisor.getItemAt(i)).getIdPersona() == m.getIdSupervisor()) {
                    cboSupervisor.setSelectedIndex(i);
                }
            }
            modeloHorario.setRowCount(0);
            for (HorarioMedico h : m.getHorarios()) {
                modeloHorario.addRow(new Object[]{HorarioMedico.nombreDia(h.getDia()), Formato.hora(h.getDesde()),
                        Formato.hora(h.getHasta())});
            }
            btnActivo.setText(activoActual ? "Desactivar" : "Activar");
            btnActivo.setVisible(true);
            aviso.ocultar();
        });
    }

    private void limpiar() {
        idActual = 0;
        activoActual = true;
        tablaLista.clearSelection();
        lblTitulo.setText("Nuevo médico");
        for (JTextField t : new JTextField[]{txtDocumento, txtNombres, txtApellidos, txtRegistro, txtExperiencia}) {
            t.setText("");
        }
        checks.values().forEach(c -> c.setSelected(false));
        llenarSupervisores();
        modeloHorario.setRowCount(0);
        btnActivo.setVisible(false);
        aviso.ocultar();
    }

    /** Lee la tabla de horario. Devuelve null y muestra el error si una fila está mal escrita. */
    private List<HorarioMedico> leerHorario() {
        if (tablaHorario.isEditing()) {
            tablaHorario.getCellEditor().stopCellEditing();
        }
        List<HorarioMedico> horario = new ArrayList<>();
        for (int i = 0; i < modeloHorario.getRowCount(); i++) {
            String dia = String.valueOf(modeloHorario.getValueAt(i, 0));
            LocalTime desde = Validador.hora(String.valueOf(modeloHorario.getValueAt(i, 1)));
            LocalTime hasta = Validador.hora(String.valueOf(modeloHorario.getValueAt(i, 2)));
            DayOfWeek d = null;
            for (DayOfWeek x : DayOfWeek.values()) {
                if (HorarioMedico.nombreDia(x).equals(dia)) {
                    d = x;
                }
            }
            if (d == null || desde == null || hasta == null) {
                aviso.error("Revise la fila " + (i + 1) + " del horario: las horas van como HH:mm.");
                return null;
            }
            horario.add(new HorarioMedico(d, desde, hasta));
        }
        return horario;
    }

    private void guardar() {
        if (!Validador.soloDigitos(txtDocumento.getText().trim(), 5, 15)
                || Validador.vacio(txtNombres.getText()) || Validador.vacio(txtApellidos.getText())
                || Validador.vacio(txtRegistro.getText())) {
            aviso.error("Documento (solo dígitos), nombres, apellidos y registro médico son obligatorios.");
            return;
        }
        int experiencia;
        try {
            experiencia = Integer.parseInt(txtExperiencia.getText().trim());
        } catch (NumberFormatException ex) {
            aviso.error("Los años de experiencia deben ser un número entero.");
            return;
        }
        List<Integer> especialidades = new ArrayList<>();
        checks.forEach((id, c) -> {
            if (c.isSelected()) {
                especialidades.add(id);
            }
        });
        List<HorarioMedico> horario = leerHorario();
        if (horario == null) {
            return;
        }
        Object sup = cboSupervisor.getSelectedItem();
        Integer idSupervisor = sup instanceof MedicoResumen m ? m.getIdPersona() : null;
        MedicoNuevo medico = new MedicoNuevo(idActual, (String) cboTipoDoc.getSelectedItem(),
                txtDocumento.getText().trim(), txtNombres.getText().trim(), txtApellidos.getText().trim(),
                txtRegistro.getText().trim(), experiencia, especialidades, idSupervisor, horario);

        SegundoPlano.ejecutar(this, () -> idActual == 0 ? 0 : medicos.citasAfectadas(idActual, horario), afectadas -> {
            if (afectadas > 0) {                                                      // HU-16 caso 2
                int r = JOptionPane.showConfirmDialog(this, "Con el horario nuevo quedan " + afectadas
                                + " citas programadas por fuera del horario. ¿Guardar de todos modos?",
                        "Citas afectadas", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (r != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            btnGuardar.setEnabled(false);
            SegundoPlano.ejecutar(this, () -> medicos.guardar(medico), id -> {
                aviso.exito("Médico guardado: " + medico.getNombres() + " " + medico.getApellidos() + ".");
                cargar();
            }, () -> btnGuardar.setEnabled(true));
        });
    }

    private void cambiarActivo() {
        boolean nuevo = !activoActual;
        SegundoPlano.ejecutar(this, () -> {
            medicos.cambiarActivo(idActual, nuevo);
            return null;
        }, x -> {
            activoActual = nuevo;
            btnActivo.setText(nuevo ? "Desactivar" : "Activar");
            aviso.info(nuevo ? "Médico activado." : "Médico desactivado: ya no aparece en la disponibilidad (HU-16 caso 3).");
        });
    }
}
