package controlador;

import modelo.Catalogo;
import modelo.HorarioMedico;
import modelo.ItemCatalogo;
import modelo.MedicoNuevo;
import modelo.MedicoResumen;
import servicio.CatalogoService;
import servicio.MedicoService;
import util.Formato;
import util.Validador;
import vista.admin.MedicosPanel;
import vista.comun.MensajeError;
import vista.comun.TablaHelper;

import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Controlador de médicos y horarios (HU-16). */
public class ControladorMedicos implements ControladorPantalla, ActionListener, ListSelectionListener {
    private final MedicosPanel vista;
    private final MedicoService modelo;
    private final CatalogoService catalogos;
    private List<MedicoResumen> lista = new ArrayList<>();
    private List<ItemCatalogo> especialidades = new ArrayList<>();   // misma posición que las casillas
    private int idActual = 0;                                        // 0 = médico nuevo
    private boolean activoActual = true;

    public ControladorMedicos(MedicosPanel vista, MedicoService modelo, CatalogoService catalogos) {
        this.vista = vista;
        this.modelo = modelo;
        this.catalogos = catalogos;
        this.vista.getTablaLista().getSelectionModel().addListSelectionListener(this);
        this.vista.getBtnNuevo().addActionListener(this);
        this.vista.getBtnFranja().addActionListener(this);
        this.vista.getBtnQuitar().addActionListener(this);
        this.vista.getBtnGuardar().addActionListener(this);
        this.vista.getBtnActivo().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object fuente = e.getSource();
        if (fuente == vista.getBtnNuevo()) {
            limpiar();
        } else if (fuente == vista.getBtnFranja()) {
            vista.agregarFranja();
        } else if (fuente == vista.getBtnQuitar()) {
            vista.quitarFranjaElegida();
        } else if (fuente == vista.getBtnGuardar()) {
            guardar();
        } else if (fuente == vista.getBtnActivo()) {
            cambiarActivo();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            abrirElegido();
        }
    }

    private void cargar() {
        try {
            lista = new ArrayList<>(modelo.listar());
            especialidades = catalogos.listarActivos(Catalogo.ESPECIALIDAD);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getModeloLista().setRowCount(0);
        for (MedicoResumen m : lista) {
            vista.getModeloLista().addRow(new Object[]{m.getNombreCompleto(), m.getRegistroMedico(),
                    m.getEspecialidades(), m.isActivo() ? "activo" : "inactivo"});
        }
        List<String> nombres = new ArrayList<>();
        for (ItemCatalogo e : especialidades) {
            nombres.add(e.getNombre());
        }
        vista.armarEspecialidades(nombres);
        llenarSupervisores();
    }

    /** Supervisor: cualquier médico activo menos el que se está editando (HU-16 caso 4). */
    private void llenarSupervisores() {
        vista.getCboSupervisor().removeAllItems();
        vista.getCboSupervisor().addItem(MedicosPanel.SIN_SUPERVISOR);
        for (MedicoResumen m : lista) {
            if (m.isActivo() && m.getIdPersona() != idActual) {
                vista.getCboSupervisor().addItem(m);
            }
        }
    }

    private void abrirElegido() {
        int fila = TablaHelper.filaModelo(vista.getTablaLista());
        if (fila < 0) {
            return;
        }
        MedicoResumen elegido = lista.get(fila);
        MedicoNuevo m;
        try {
            m = modelo.cargar(elegido.getIdPersona());
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (m == null) {
            return;
        }
        idActual = m.getIdPersona();
        activoActual = elegido.isActivo();
        vista.getLblTitulo().setText(elegido.getNombreCompleto());
        vista.getCboTipoDoc().setSelectedItem(m.getTipoDocumento());
        vista.getTxtDocumento().setText(m.getNumDocumento());
        vista.getTxtNombres().setText(m.getNombres());
        vista.getTxtApellidos().setText(m.getApellidos());
        vista.getTxtRegistro().setText(m.getRegistroMedico());
        vista.getTxtExperiencia().setText(String.valueOf(m.getAniosExperiencia()));
        for (int i = 0; i < especialidades.size(); i++) {
            boolean tiene = m.getIdEspecialidades().contains(especialidades.get(i).getId());
            vista.getChecksEspecialidad().get(i).setSelected(tiene);
        }
        llenarSupervisores();
        vista.getCboSupervisor().setSelectedIndex(0);
        for (int i = 1; i < vista.getCboSupervisor().getItemCount(); i++) {
            MedicoResumen posible = (MedicoResumen) vista.getCboSupervisor().getItemAt(i);
            if (m.getIdSupervisor() != null && posible.getIdPersona() == m.getIdSupervisor()) {
                vista.getCboSupervisor().setSelectedIndex(i);
            }
        }
        vista.getModeloHorario().setRowCount(0);
        for (HorarioMedico h : m.getHorarios()) {
            vista.getModeloHorario().addRow(new Object[]{HorarioMedico.nombreDia(h.getDia()),
                    Formato.hora(h.getDesde()), Formato.hora(h.getHasta())});
        }
        vista.mostrarEstado(activoActual);
        vista.getAviso().ocultar();
    }

    private void limpiar() {
        idActual = 0;
        activoActual = true;
        vista.limpiarFicha();
        llenarSupervisores();
    }

    /** Lee la tabla de horario. Devuelve null y muestra el error si una fila está mal escrita. */
    private List<HorarioMedico> leerHorario() {
        vista.terminarEdicionHorario();
        List<HorarioMedico> horario = new ArrayList<>();
        for (int i = 0; i < vista.getModeloHorario().getRowCount(); i++) {
            String dia = String.valueOf(vista.getModeloHorario().getValueAt(i, 0));
            LocalTime desde = Validador.hora(String.valueOf(vista.getModeloHorario().getValueAt(i, 1)));
            LocalTime hasta = Validador.hora(String.valueOf(vista.getModeloHorario().getValueAt(i, 2)));
            DayOfWeek d = null;
            for (DayOfWeek x : DayOfWeek.values()) {
                if (HorarioMedico.nombreDia(x).equals(dia)) {
                    d = x;
                }
            }
            if (d == null || desde == null || hasta == null) {
                vista.getAviso().error("Revise la fila " + (i + 1) + " del horario: las horas van como HH:mm.");
                return null;
            }
            horario.add(new HorarioMedico(d, desde, hasta));
        }
        return horario;
    }

    private void guardar() {
        String documento = vista.getTxtDocumento().getText().trim();
        if (!Validador.soloDigitos(documento, 5, 15)
                || Validador.vacio(vista.getTxtNombres().getText()) || Validador.vacio(vista.getTxtApellidos().getText())
                || Validador.vacio(vista.getTxtRegistro().getText())) {
            vista.getAviso().error("Documento (solo dígitos), nombres, apellidos y registro médico son obligatorios.");
            return;
        }
        int experiencia;
        try {
            experiencia = Integer.parseInt(vista.getTxtExperiencia().getText().trim());
        } catch (NumberFormatException ex) {
            vista.getAviso().error("Los años de experiencia deben ser un número entero.");
            return;
        }
        List<Integer> idEspecialidades = new ArrayList<>();
        for (int i = 0; i < especialidades.size(); i++) {
            if (vista.getChecksEspecialidad().get(i).isSelected()) {
                idEspecialidades.add(especialidades.get(i).getId());
            }
        }
        List<HorarioMedico> horario = leerHorario();
        if (horario == null) {
            return;
        }
        Integer idSupervisor = null;
        Object sup = vista.getCboSupervisor().getSelectedItem();
        if (sup instanceof MedicoResumen) {                              // "Sin supervisor" es un texto
            idSupervisor = ((MedicoResumen) sup).getIdPersona();
        }
        MedicoNuevo medico = new MedicoNuevo(idActual, (String) vista.getCboTipoDoc().getSelectedItem(), documento,
                vista.getTxtNombres().getText().trim(), vista.getTxtApellidos().getText().trim(),
                vista.getTxtRegistro().getText().trim(), experiencia, idEspecialidades, idSupervisor, horario);
        try {
            int afectadas = idActual == 0 ? 0 : modelo.citasAfectadas(idActual, horario);
            if (afectadas > 0) {                                                      // HU-16 caso 2
                boolean seguir = vista.confirmar("Con el horario nuevo quedan " + afectadas
                        + " citas programadas por fuera del horario. ¿Guardar de todos modos?", "Citas afectadas");
                if (!seguir) {
                    return;
                }
            }
            modelo.guardar(medico);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cargar();                                      // vuelve a armar las casillas: la ficha queda para uno nuevo
        limpiar();
        vista.getAviso().exito("Médico guardado: " + medico.getNombres() + " " + medico.getApellidos() + ".");
    }

    private void cambiarActivo() {
        boolean nuevo = !activoActual;
        try {
            modelo.cambiarActivo(idActual, nuevo);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        activoActual = nuevo;
        vista.mostrarEstado(nuevo);
        if (nuevo) {
            vista.getAviso().info("Médico activado.");
        } else {
            vista.getAviso().info("Médico desactivado: ya no aparece en la disponibilidad (HU-16 caso 3).");
        }
    }
}
