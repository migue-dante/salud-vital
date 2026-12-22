package controlador;

import config.ModoDatos;
import modelo.Catalogo;
import modelo.FranjaLibre;
import modelo.ItemCatalogo;
import modelo.PacienteResumen;
import modelo.TurnoNuevo;
import modelo.TurnoResumen;
import servicio.CatalogoService;
import servicio.PacienteService;
import servicio.TurnoService;
import util.Formato;
import vista.comun.MensajeError;
import vista.comun.TablaHelper;
import vista.recepcion.TurnosPanel;

import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Controlador de turnos sin cita (HU-09). */
public class ControladorTurnos implements ControladorPantalla, ActionListener, ListSelectionListener {
    private final TurnosPanel vista;
    private final TurnoService modelo;
    private final CatalogoService catalogos;
    private final PacienteService pacientes;
    private final ControladorPrincipal principal;      // para abrir Atención y caja al pasar a consulta

    private PacienteResumen paciente;
    private FranjaLibre medicoLibre;
    private List<TurnoResumen> lista = new ArrayList<>();

    public ControladorTurnos(TurnosPanel vista, TurnoService modelo, CatalogoService catalogos,
                             PacienteService pacientes, ControladorPrincipal principal) {
        this.vista = vista;
        this.modelo = modelo;
        this.catalogos = catalogos;
        this.pacientes = pacientes;
        this.principal = principal;
        this.vista.getBtnBuscar().addActionListener(this);
        this.vista.getTxtPaciente().addActionListener(this);      // Enter en el documento también busca
        this.vista.getCboEspecialidad().addActionListener(this);
        this.vista.getBtnAsignar().addActionListener(this);
        this.vista.getBtnPasar().addActionListener(this);
        this.vista.getBtnCancelar().addActionListener(this);
        this.vista.getTabla().getSelectionModel().addListSelectionListener(this);
    }

    @Override
    public void alMostrar() {
        if (vista.getCboEspecialidad().getItemCount() == 0) {       // los combos se llenan una sola vez
            cargarCombos();
        }
        cargarLista();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object fuente = e.getSource();
        if (fuente == vista.getBtnBuscar() || fuente == vista.getTxtPaciente()) {
            buscarPaciente();
        } else if (fuente == vista.getCboEspecialidad()) {
            buscarMedico();
        } else if (fuente == vista.getBtnAsignar()) {
            asignar();
        } else if (fuente == vista.getBtnPasar()) {
            pasarAConsulta();
        } else if (fuente == vista.getBtnCancelar()) {
            cancelar();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        actualizarBotones();
    }

    private void cargarCombos() {
        List<ItemCatalogo> especialidades;
        List<ItemCatalogo> tipos;
        try {
            especialidades = catalogos.listarActivos(Catalogo.ESPECIALIDAD);
            tipos = catalogos.listarActivos(Catalogo.TIPO_CONSULTA);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        for (ItemCatalogo t : tipos) {
            vista.getCboTipo().addItem(t);
        }
        for (ItemCatalogo esp : especialidades) {
            vista.getCboEspecialidad().addItem(esp);        // el primero dispara buscarMedico()
        }
    }

    private void buscarPaciente() {
        String doc = vista.getTxtPaciente().getText().trim();
        if (doc.isEmpty()) {
            vista.setPaciente("Escriba el documento del paciente.");
            return;
        }
        try {
            paciente = pacientes.buscarPorDocumento(doc);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (paciente == null) {
            vista.setPaciente("No hay paciente con ese documento. Regístrelo en Pacientes.");
        } else {
            vista.setPaciente(paciente.getNombreCompleto() + " · " + paciente.getCategoria());
        }
    }

    /** Pregunta qué médico de la especialidad está libre ahora (HU-09 casos 1 y 2). */
    private void buscarMedico() {
        ItemCatalogo esp = (ItemCatalogo) vista.getCboEspecialidad().getSelectedItem();
        if (esp == null) {
            return;
        }
        vista.getAviso().ocultar();
        try {
            medicoLibre = modelo.medicoLibreAhora(esp.getId());
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (medicoLibre == null) {
            vista.mostrarMedicoLibre(null, null);
            vista.getAviso().error("No hay médicos de " + esp.getNombre() + " disponibles en este momento. "
                    + "No se puede asignar el turno.");
        } else {
            vista.mostrarMedicoLibre(medicoLibre.getMedico(), Formato.hora(medicoLibre.getHora()));
        }
    }

    private void asignar() {
        ItemCatalogo tipo = (ItemCatalogo) vista.getCboTipo().getSelectedItem();
        if (paciente == null) {
            vista.getAviso().error("Primero busque al paciente por su documento.");
            return;
        }
        if (medicoLibre == null || tipo == null) {
            vista.getAviso().error("Elija una especialidad con médico disponible y el tipo de consulta.");
            return;
        }
        TurnoNuevo nuevo = new TurnoNuevo(paciente.getIdPersona(), medicoLibre.getIdMedico(), tipo.getId());
        int numero;
        try {
            numero = modelo.asignar(nuevo);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        String nombre = paciente.getNombreCompleto();
        String medico = medicoLibre.getMedico();
        vista.getAviso().exito("Turno " + numero + " asignado. " + nombre + " queda en espera con " + medico + ".");
        if (ModoDatos.DATOS_DE_MENTIRA) {
            // Sin base la lista de mentira no cambia sola: el turno se agrega aquí (el id es el mismo número).
            lista.add(new TurnoResumen(numero, numero, nombre, medico, tipo.getNombre(), LocalTime.now(), "en espera"));
            pintarLista();
        } else {
            cargarLista();          // la base devuelve el turno nuevo con su id_turno real (no es el número)
        }
    }

    private void cargarLista() {
        try {
            lista = new ArrayList<>(modelo.delDia(LocalDate.now()));
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        pintarLista();
    }

    private void pintarLista() {
        vista.getModelo().setRowCount(0);
        int enEspera = 0;
        for (TurnoResumen t : lista) {
            vista.getModelo().addRow(new Object[]{t.getNumTurno(), t.getPaciente(), t.getMedico(), t.getTipoConsulta(),
                    Formato.hora(t.getHoraAsignacion()), t.getEstado()});
            if (t.getEstado().equals("en espera")) {
                enEspera++;
            }
        }
        vista.setConteo(Formato.fecha(LocalDate.now()) + " · " + enEspera + " en espera");
        actualizarBotones();
    }

    private TurnoResumen turnoElegido() {
        int fila = TablaHelper.filaModelo(vista.getTabla());
        return fila < 0 ? null : lista.get(fila);
    }

    private void actualizarBotones() {
        TurnoResumen t = turnoElegido();
        vista.habilitarAcciones(t != null && t.getEstado().equals("en espera"));
    }

    /** Cambia el estado del turno en la lista que se ve, sin volver a consultar. */
    private void cambiarEstado(TurnoResumen t, String estado) {
        for (int i = 0; i < lista.size(); i++) {
            TurnoResumen x = lista.get(i);
            if (x.getIdTurno() == t.getIdTurno()) {
                lista.set(i, new TurnoResumen(x.getIdTurno(), x.getNumTurno(), x.getPaciente(), x.getMedico(),
                        x.getTipoConsulta(), x.getHoraAsignacion(), estado));
            }
        }
        pintarLista();
    }

    private void pasarAConsulta() {
        TurnoResumen t = turnoElegido();
        if (t == null) {
            return;
        }
        try {
            modelo.iniciarAtencion(t.getIdTurno());
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cambiarEstado(t, "atendido");
        principal.mostrar(ControladorPrincipal.ATENCION);       // la atención nueva se ve en Atención y caja
    }

    private void cancelar() {
        TurnoResumen t = turnoElegido();
        if (t == null) {
            return;
        }
        try {
            modelo.cancelar(t.getIdTurno());
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cambiarEstado(t, "cancelado");
        vista.getAvisoLista().info("Turno " + t.getNumTurno() + " cancelado.");
    }
}
