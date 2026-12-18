package controlador;

import modelo.Catalogo;
import modelo.CitaNueva;
import modelo.CitaResumen;
import modelo.DetalleCosto;
import modelo.EstadoCita;
import modelo.FranjaLibre;
import modelo.ItemCatalogo;
import modelo.PacienteResumen;
import servicio.CatalogoService;
import servicio.CitaService;
import servicio.CostoService;
import servicio.MedicoService;
import servicio.PacienteService;
import util.Formato;
import vista.comun.BotonHora;
import vista.comun.MensajeError;
import vista.comun.TablaHelper;
import vista.recepcion.CitasPanel;

import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Controlador de citas (HU-06 a HU-08): agendar, cancelar, registrar llegada y no asistió. */
public class ControladorCitas implements ControladorPantalla, ActionListener, ListSelectionListener, ChangeListener {
    private final CitasPanel vista;
    private final CitaService modelo;
    private final MedicoService medicos;
    private final CatalogoService catalogos;
    private final CostoService costos;
    private final PacienteService pacientes;

    private PacienteResumen paciente;
    private final Map<String, List<FranjaLibre>> franjasPorMedico = new LinkedHashMap<>();
    private final List<BotonHora> botonesHora = new ArrayList<>();
    private final List<FranjaLibre> franjasDeBotones = new ArrayList<>();   // misma posición que botonesHora
    private FranjaLibre horaElegida;
    private FranjaLibre pendiente;                 // franja que llegó desde Disponibilidad
    private ItemCatalogo especialidadPendiente;    // su especialidad, por si los combos aún no han cargado
    private boolean llenando;                      // mientras se llenan los combos no se reacciona a sus eventos
    private List<CitaResumen> citasDelDia = new ArrayList<>();

    public ControladorCitas(CitasPanel vista, CitaService modelo, MedicoService medicos, CatalogoService catalogos,
                            CostoService costos, PacienteService pacientes) {
        this.vista = vista;
        this.modelo = modelo;
        this.medicos = medicos;
        this.catalogos = catalogos;
        this.costos = costos;
        this.pacientes = pacientes;
        this.vista.getBtnBuscar().addActionListener(this);
        this.vista.getTxtPaciente().addActionListener(this);      // Enter en el documento también busca
        this.vista.getCboEspecialidad().addActionListener(this);
        this.vista.getTxtFecha().addChangeListener(this);
        this.vista.getCboMedico().addActionListener(this);
        this.vista.getCboTipo().addActionListener(this);
        this.vista.getBtnAgendar().addActionListener(this);
        this.vista.getBtnVer().addActionListener(this);
        this.vista.getTxtDia().addChangeListener(this);
        this.vista.getTabla().getSelectionModel().addListSelectionListener(this);
        this.vista.getBtnLlegada().addActionListener(this);
        this.vista.getBtnNoAsistio().addActionListener(this);
        this.vista.getBtnCancelar().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        if (vista.getCboEspecialidad().getItemCount() == 0) {        // los combos se llenan una sola vez
            cargarCombos();
        }
        cargarDia();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object fuente = e.getSource();
        if (fuente == vista.getBtnBuscar() || fuente == vista.getTxtPaciente()) {
            buscarPaciente();
        } else if (fuente == vista.getCboEspecialidad()) {
            if (!llenando) {
                cargarMedicos();
            }
        } else if (fuente == vista.getCboMedico()) {
            if (!llenando) {
                pintarHoras();
            }
        } else if (fuente == vista.getCboTipo()) {
            if (!llenando) {
                calcularCosto();
            }
        } else if (fuente == vista.getBtnAgendar()) {
            agendar();
        } else if (fuente == vista.getBtnVer()) {
            cargarDia();
        } else if (fuente == vista.getBtnLlegada()) {
            registrarLlegada();
        } else if (fuente == vista.getBtnNoAsistio()) {
            marcarNoAsistio();
        } else if (fuente == vista.getBtnCancelar()) {
            cancelar();
        } else {
            int i = botonesHora.indexOf(fuente);                   // ¿fue un botón de hora?
            if (i >= 0) {
                elegirHora(franjasDeBotones.get(i));
            }
        }
    }

    /** Cambió una de las dos fechas (la de agendar o la del día que se está viendo). */
    @Override
    public void stateChanged(ChangeEvent e) {
        if (e.getSource() == vista.getTxtFecha()) {
            if (!llenando) {
                cargarMedicos();
            }
        } else if (e.getSource() == vista.getTxtDia()) {
            cargarDia();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        actualizarBotones();
    }

    /** La recepcionista eligió una franja en Disponibilidad: se copia aquí (especialidad, fecha, médico y hora). */
    public void prellenar(ItemCatalogo especialidad, FranjaLibre franja) {
        pendiente = franja;
        especialidadPendiente = especialidad;
        llenando = true;                                   // que el cambio de fecha no recargue todavía
        vista.getTxtFecha().setFecha(franja.getFecha());
        llenando = false;
        if (vista.getCboEspecialidad().getItemCount() > 0) {   // si aún no hay especialidades, se aplica al cargarlas
            aplicarEspecialidadPendiente();
        }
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
        llenando = true;
        for (ItemCatalogo esp : especialidades) {
            vista.getCboEspecialidad().addItem(esp);
        }
        for (ItemCatalogo t : tipos) {
            vista.getCboTipo().addItem(t);
        }
        llenando = false;
        aplicarEspecialidadPendiente();               // sin franja pendiente, solo carga los médicos
    }

    /** Elige la especialidad que llegó de Disponibilidad y carga sus médicos y horas. */
    private void aplicarEspecialidadPendiente() {
        ItemCatalogo esp = especialidadPendiente;
        especialidadPendiente = null;
        llenando = true;
        for (int i = 0; esp != null && i < vista.getCboEspecialidad().getItemCount(); i++) {
            if (vista.getCboEspecialidad().getItemAt(i).getId() == esp.getId()) {
                vista.getCboEspecialidad().setSelectedIndex(i);
            }
        }
        llenando = false;
        cargarMedicos();
    }

    // ---------- Agendar ----------

    private void buscarPaciente() {
        String doc = vista.getTxtPaciente().getText().trim();
        vista.getAvisoDeuda().ocultar();
        if (doc.isEmpty()) {
            vista.setPaciente("Escriba el documento del paciente.");
            return;
        }
        BigDecimal deuda = BigDecimal.ZERO;
        try {
            paciente = pacientes.buscarPorDocumento(doc);
            if (paciente != null) {
                deuda = modelo.deudaPendiente(paciente.getIdPersona());
            }
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (paciente == null) {
            vista.setPaciente("No hay paciente con ese documento. Regístrelo en Pacientes.");
        } else {
            vista.setPaciente(paciente.getNombreCompleto() + " · " + paciente.getCategoria());
        }
        if (deuda.signum() > 0) {                                           // HU-06 caso 3
            vista.getAvisoDeuda().alerta("Deuda pendiente: " + Formato.pesos(deuda)
                    + ". Puede agendar, pero avísele al paciente.");
        }
        calcularCosto();
    }

    /** Médicos de la especialidad con horas libres en esa fecha (el mismo servicio de Disponibilidad). */
    private void cargarMedicos() {
        ItemCatalogo esp = (ItemCatalogo) vista.getCboEspecialidad().getSelectedItem();
        LocalDate fecha = vista.getTxtFecha().getFecha();
        if (esp == null) {
            return;
        }
        List<FranjaLibre> franjas;
        try {
            franjas = medicos.disponibles(esp.getId(), fecha);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        franjasPorMedico.clear();
        for (FranjaLibre f : franjas) {
            List<FranjaLibre> delMedico = franjasPorMedico.get(f.getMedico());
            if (delMedico == null) {
                delMedico = new ArrayList<>();
                franjasPorMedico.put(f.getMedico(), delMedico);
            }
            delMedico.add(f);
        }
        llenando = true;
        vista.getCboMedico().removeAllItems();
        for (String medico : franjasPorMedico.keySet()) {
            vista.getCboMedico().addItem(medico);
        }
        if (pendiente != null) {
            vista.getCboMedico().setSelectedItem(pendiente.getMedico());
        }
        llenando = false;
        pintarHoras();                                // una sola vez, ya con el médico elegido
    }

    /** Un botón por hora libre del médico elegido; si llegó una franja de Disponibilidad, queda marcada. */
    private void pintarHoras() {
        List<FranjaLibre> horas = franjasPorMedico.get((String) vista.getCboMedico().getSelectedItem());
        if (horas == null) {
            horas = new ArrayList<>();
        }
        List<String> textos = new ArrayList<>();
        for (FranjaLibre f : horas) {
            textos.add(Formato.hora(f.getHora()));
        }
        List<BotonHora> botones = vista.mostrarHoras(textos);
        botonesHora.clear();
        franjasDeBotones.clear();
        elegirHora(null);
        for (int i = 0; i < botones.size(); i++) {
            FranjaLibre f = horas.get(i);
            botones.get(i).addActionListener(this);
            botonesHora.add(botones.get(i));
            franjasDeBotones.add(f);
            if (pendiente != null && pendiente.getIdMedico() == f.getIdMedico()
                    && pendiente.getHora().equals(f.getHora())) {
                botones.get(i).setSelected(true);
                elegirHora(f);
            }
        }
        pendiente = null;
    }

    private void elegirHora(FranjaLibre f) {
        horaElegida = f;
        vista.setHoraElegida(f == null ? null : Formato.hora(f.getHora()));
    }

    private void calcularCosto() {
        ItemCatalogo tipo = (ItemCatalogo) vista.getCboTipo().getSelectedItem();
        if (paciente == null || tipo == null) {
            vista.sinCosto("Busque al paciente para ver el costo.");
            return;
        }
        DetalleCosto d;
        try {
            d = costos.calcular(tipo.getId(), paciente.getIdPersona());
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.mostrarCosto("<html>Costo base " + Formato.pesos(d.getCostoBase())
                + " &nbsp;·&nbsp; Descuento " + Formato.porcentaje(d.getPorcentajeDescuento())
                + " &nbsp;·&nbsp; <b>Total " + Formato.pesos(d.getTotal()) + "</b></html>");
    }

    private void agendar() {
        ItemCatalogo tipo = (ItemCatalogo) vista.getCboTipo().getSelectedItem();
        if (paciente == null) {
            vista.getAvisoAgendar().error("Primero busque al paciente por su documento.");
            return;
        }
        if (tipo == null || horaElegida == null) {
            vista.getAvisoAgendar().error("Elija el tipo de consulta y una hora disponible.");
            return;
        }
        CitaNueva nueva = new CitaNueva(paciente.getIdPersona(), horaElegida.getIdMedico(), tipo.getId(),
                horaElegida.getFecha(), horaElegida.getHora());
        String resumen = paciente.getNombreCompleto() + " con " + horaElegida.getMedico() + ", "
                + Formato.fecha(nueva.getFecha()) + " a las " + Formato.hora(nueva.getHora());
        try {
            modelo.agendar(nueva);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getAvisoAgendar().exito("Cita agendada: " + resumen + ". Queda programada.");   // HU-06 caso 1
        cargarMedicos();
        cargarDia();
    }

    // ---------- Citas del día ----------

    private void cargarDia() {
        try {
            citasDelDia = new ArrayList<>(modelo.citasDelDia(vista.getTxtDia().getFecha()));
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        pintarDia();
    }

    private void pintarDia() {
        vista.getModelo().setRowCount(0);
        for (CitaResumen c : citasDelDia) {
            vista.getModelo().addRow(new Object[]{Formato.hora(c.getHora()), c.getPaciente(), c.getMedico(),
                    c.getTipoConsulta(), textoEstado(c.getEstado())});
        }
        actualizarBotones();
    }

    private static String textoEstado(EstadoCita e) {
        return e == EstadoCita.NO_ASISTIO ? "no asistió" : e.getValorBD();
    }

    private CitaResumen citaElegida() {
        int fila = TablaHelper.filaModelo(vista.getTabla());
        return fila < 0 ? null : citasDelDia.get(fila);
    }

    /** Los botones siguen las transiciones permitidas de EstadoCita (puedePasarA). */
    private void actualizarBotones() {
        CitaResumen c = citaElegida();
        if (c == null) {
            vista.habilitarAcciones(false, false, false);
            return;
        }
        boolean esHoy = LocalDate.now().equals(vista.getTxtDia().getFecha());
        vista.habilitarAcciones(esHoy && c.getEstado().puedePasarA(EstadoCita.EN_CURSO),   // HU-08 caso 1
                c.getEstado().puedePasarA(EstadoCita.NO_ASISTIO),
                c.getEstado().puedePasarA(EstadoCita.CANCELADA));                       // HU-07 caso 2
    }

    /** Cambia el estado de la fila en la lista (así se ve el cambio aunque el servicio aún sea de mentira). */
    private void cambiarEstado(CitaResumen c, EstadoCita nuevo) {
        for (int i = 0; i < citasDelDia.size(); i++) {
            CitaResumen x = citasDelDia.get(i);
            if (x.getIdCita() == c.getIdCita()) {
                citasDelDia.set(i, new CitaResumen(x.getIdCita(), x.getHora(), x.getPaciente(), x.getMedico(),
                        x.getTipoConsulta(), nuevo));
            }
        }
        pintarDia();
    }

    private void registrarLlegada() {
        CitaResumen c = citaElegida();
        if (c == null) {
            return;
        }
        try {
            modelo.registrarLlegada(c.getIdCita());
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cambiarEstado(c, EstadoCita.EN_CURSO);
        vista.getAvisoDia().exito("Llegada registrada a las " + Formato.hora(LocalTime.now()) + ". " + c.getPaciente()
                + " queda en curso; la atención se abrió en Atención y caja.");
    }

    private void marcarNoAsistio() {
        CitaResumen c = citaElegida();
        if (c == null) {
            return;
        }
        if (c.getHora().isAfter(LocalTime.now()) && LocalDate.now().equals(vista.getTxtDia().getFecha())) {
            vista.getAvisoDia().alerta("La hora de la cita todavía no ha pasado.");       // HU-08 caso 3
            return;
        }
        try {
            modelo.marcarNoAsistio(c.getIdCita());
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cambiarEstado(c, EstadoCita.NO_ASISTIO);
        vista.getAvisoDia().info("La cita de " + c.getPaciente() + " quedó como no asistió.");
    }

    private void cancelar() {
        CitaResumen c = citaElegida();
        if (c == null) {
            return;
        }
        String motivo = vista.pedirMotivo("Motivo de la cancelación de " + c.getPaciente()
                + " (" + Formato.hora(c.getHora()) + "):");
        if (motivo == null) {
            return;
        }
        try {
            modelo.cancelar(c.getIdCita(), motivo);                                 // HU-07 casos 1 y 3
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cambiarEstado(c, EstadoCita.CANCELADA);
        vista.getAvisoDia().exito("Cita cancelada. El horario de las " + Formato.hora(c.getHora()) + " quedó libre.");
    }
}
