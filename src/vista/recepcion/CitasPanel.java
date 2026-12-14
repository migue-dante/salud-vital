package vista.recepcion;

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
import vista.comun.Accion;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.BotonHora;
import vista.comun.CampoFecha;
import vista.comun.DosLineas;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Citas (HU-06 a HU-08): agendar a la izquierda y las citas del día con sus acciones a la derecha. */
public class CitasPanel extends Pantalla {
    private final CitaService citas = new CitaService();
    private final MedicoService medicos = new MedicoService();
    private final CatalogoService catalogos = new CatalogoService();
    private final CostoService costos = new CostoService();
    private final PacienteService pacientes = new PacienteService();

    // Agendar
    private final JTextField txtPaciente = new JTextField();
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
    // Como el mockup: el tipo de consulta va debajo del paciente y las acciones van en cada fila.
    private final DefaultTableModel modelo =
            TablaHelper.modeloConAcciones("Hora", "Paciente", "Médico", "Estado", "Acciones");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Aviso avisoDia = new Aviso();

    // Tarjeta para cancelar con su motivo, debajo de la tabla (HU-07)
    private final JPanel tarjetaCancelar = Estilos.tarjetaVertical();
    private final JLabel lblCancelar = Estilos.etiqueta(" ", Font.BOLD, 15f, new java.awt.Color(0x8C1D18));
    private final JTextArea txtMotivo = new JTextArea(3, 30);
    private CitaResumen citaACancelar;

    private PacienteResumen paciente;
    private final Map<String, List<FranjaLibre>> franjasPorMedico = new LinkedHashMap<>();
    private FranjaLibre horaElegida;
    private FranjaLibre pendiente;                 // franja que llegó desde Disponibilidad
    private ItemCatalogo especialidadPendiente;    // su especialidad, por si los combos aún no han cargado
    private boolean llenando;                      // mientras se llenan los combos no se reacciona a sus eventos
    private List<CitaResumen> citasDelDia = new ArrayList<>();

    public CitasPanel() {
        super("Citas", "Agende, cancele o registre la llegada de los pacientes (HU-06 a HU-08).");
        setCuerpo(Estilos.dosColumnas(armarAgendar(), armarDia(), 0.38));
    }

    @Override
    public void alMostrar() {
        if (cboEspecialidad.getItemCount() == 0) {
            SegundoPlano.ejecutar(this, () -> new Object[]{
                    catalogos.listarActivos(Catalogo.ESPECIALIDAD), catalogos.listarActivos(Catalogo.TIPO_CONSULTA)}, d -> {
                @SuppressWarnings("unchecked") List<ItemCatalogo> esp = (List<ItemCatalogo>) d[0];
                @SuppressWarnings("unchecked") List<ItemCatalogo> tipos = (List<ItemCatalogo>) d[1];
                llenando = true;
                esp.forEach(cboEspecialidad::addItem);
                tipos.forEach(cboTipo::addItem);
                llenando = false;
                aplicarEspecialidadPendiente();               // sin franja pendiente, solo carga los médicos
            });
        }
        cargarDia();
    }

    /** La recepcionista eligió una franja en Disponibilidad: se copia aquí (especialidad, fecha, médico y hora). */
    public void prellenar(ItemCatalogo especialidad, FranjaLibre franja) {
        pendiente = franja;
        especialidadPendiente = especialidad;
        llenando = true;                                   // que el cambio de fecha no recargue todavía
        txtFecha.setFecha(franja.fecha());
        llenando = false;
        if (cboEspecialidad.getItemCount() > 0) {          // si aún no hay especialidades, se aplica al cargarlas
            aplicarEspecialidadPendiente();
        }
    }

    /** Elige la especialidad que llegó de Disponibilidad y carga sus médicos y horas. */
    private void aplicarEspecialidadPendiente() {
        ItemCatalogo esp = especialidadPendiente;
        especialidadPendiente = null;
        llenando = true;
        for (int i = 0; esp != null && i < cboEspecialidad.getItemCount(); i++) {
            if (cboEspecialidad.getItemAt(i).id() == esp.id()) {
                cboEspecialidad.setSelectedIndex(i);
            }
        }
        llenando = false;
        cargarMedicos();
    }

    // ---------- Armado de la pantalla ----------

    private JComponent armarAgendar() {
        Boton btnBuscar = Boton.oscuro("Buscar");
        btnBuscar.addActionListener(e -> buscarPaciente());
        txtPaciente.addActionListener(e -> buscarPaciente());
        JPanel filaPaciente = new JPanel(new BorderLayout(8, 0));
        filaPaciente.setOpaque(false);
        filaPaciente.add(txtPaciente, BorderLayout.CENTER);
        filaPaciente.add(btnBuscar, BorderLayout.EAST);

        cboEspecialidad.addActionListener(e -> {
            if (!llenando) {
                cargarMedicos();
            }
        });
        txtFecha.alCambiar(() -> {
            if (!llenando) {
                cargarMedicos();
            }
        });
        cboMedico.addActionListener(e -> {
            if (!llenando) {
                pintarHoras();
            }
        });
        cboTipo.addActionListener(e -> calcularCosto());
        btnAgendar.addActionListener(e -> agendar());

        panelHoras.setOpaque(false);
        panelHoras.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblCosto.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        lblCosto.setOpaque(true);
        lblCosto.setBackground(Estilos.FONDO);
        lblCosto.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        lblCosto.setAlignmentX(Component.LEFT_ALIGNMENT);
        calcularCosto();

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
        Boton btnVer = Boton.oscuro("Ver");
        btnVer.addActionListener(e -> cargarDia());
        txtDia.alCambiar(this::cargarDia);
        JPanel filtro = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filtro.setOpaque(false);
        filtro.add(Estilos.etiqueta("Día", Font.BOLD, 12f, Estilos.TEXTO));
        filtro.add(txtDia);
        filtro.add(btnVer);

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.add(Estilos.subtitulo("Citas del día"), BorderLayout.WEST);
        cabecera.add(filtro, BorderLayout.EAST);

        TablaHelper.columnaDosLineas(tabla, 1);
        TablaHelper.columnaChip(tabla, 3);
        TablaHelper.columnaAcciones(tabla, 4, this::accionesDe);
        TablaHelper.anchos(tabla, 8, 34, 20, 14, 24);
        TablaHelper.minimo(tabla, 0, 62);
        TablaHelper.minimo(tabla, 4, 150);

        armarCancelar();

        JPanel abajo = new JPanel();
        abajo.setLayout(new javax.swing.BoxLayout(abajo, javax.swing.BoxLayout.Y_AXIS));
        abajo.setOpaque(false);
        abajo.add(tarjetaCancelar);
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

    /** Tarjeta con borde rojizo: "Cancelar cita de las 08:00 · paciente", motivo obligatorio, Volver y Confirmar. */
    private void armarCancelar() {
        txtMotivo.setLineWrap(true);
        txtMotivo.setWrapStyleWord(true);
        JScrollPane scrollMotivo = new JScrollPane(txtMotivo);
        scrollMotivo.setPreferredSize(new Dimension(200, 64));

        Boton btnVolver = Boton.secundario("Volver");
        Boton btnConfirmar = Boton.peligro("Confirmar cancelación");
        btnVolver.addActionListener(e -> cerrarCancelar());
        btnConfirmar.addActionListener(e -> confirmarCancelacion());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnVolver);
        botones.add(btnConfirmar);

        tarjetaCancelar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new java.awt.Color(0xE2A29C), 1, true),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)));
        tarjetaCancelar.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjetaCancelar.add(lblCancelar);
        tarjetaCancelar.add(Box.createVerticalStrut(8));
        tarjetaCancelar.add(Estilos.campo("Motivo (obligatorio)", scrollMotivo));
        tarjetaCancelar.add(Box.createVerticalStrut(10));
        tarjetaCancelar.add(botones);
        tarjetaCancelar.setVisible(false);
    }

    // ---------- Agendar ----------

    private void buscarPaciente() {
        String doc = txtPaciente.getText().trim();
        avisoDeuda.ocultar();
        if (doc.isEmpty()) {
            lblPaciente.setText("Escriba el documento del paciente.");
            return;
        }
        SegundoPlano.ejecutar(this, () -> {
            Optional<PacienteResumen> p = pacientes.buscarPorDocumento(doc);
            BigDecimal deuda = p.isPresent() ? citas.deudaPendiente(p.get().idPersona()) : BigDecimal.ZERO;
            return new Object[]{p.orElse(null), deuda};
        }, d -> {
            paciente = (PacienteResumen) d[0];
            BigDecimal deuda = (BigDecimal) d[1];
            lblPaciente.setText(paciente == null
                    ? "No hay paciente con ese documento. Regístrelo en Pacientes."
                    : paciente.nombreCompleto() + " · " + paciente.categoria());
            if (deuda.signum() > 0) {                                           // HU-06 caso 3
                avisoDeuda.alerta("Deuda pendiente: " + Formato.pesos(deuda)
                        + ". Puede agendar, pero avísele al paciente.");
            }
            calcularCosto();
        });
    }

    /** Médicos de la especialidad con horas libres en esa fecha (el mismo servicio de Disponibilidad). */
    private void cargarMedicos() {
        ItemCatalogo esp = (ItemCatalogo) cboEspecialidad.getSelectedItem();
        LocalDate fecha = txtFecha.getFecha();
        if (esp == null) {
            return;
        }
        SegundoPlano.ejecutar(this, () -> medicos.disponibles(esp.id(), fecha), franjas -> {
            franjasPorMedico.clear();
            for (FranjaLibre f : franjas) {
                franjasPorMedico.computeIfAbsent(f.medico(), k -> new ArrayList<>()).add(f);
            }
            llenando = true;
            cboMedico.removeAllItems();
            franjasPorMedico.keySet().forEach(cboMedico::addItem);
            if (pendiente != null) {
                cboMedico.setSelectedItem(pendiente.medico());
            }
            llenando = false;
            pintarHoras();                                // una sola vez, ya con el médico elegido
        });
    }

    /** Un botón por hora libre del médico elegido; solo uno queda marcado. */
    private void pintarHoras() {
        panelHoras.removeAll();
        grupoHoras = new ButtonGroup();
        horaElegida = null;
        List<FranjaLibre> horas = franjasPorMedico.getOrDefault((String) cboMedico.getSelectedItem(), List.of());
        for (FranjaLibre f : horas) {
            JToggleButton b = new BotonHora(Formato.hora(f.hora()));
            b.setFocusPainted(false);
            b.addActionListener(e -> elegirHora(f));
            grupoHoras.add(b);
            panelHoras.add(b);
            if (pendiente != null && pendiente.idMedico() == f.idMedico() && pendiente.hora().equals(f.hora())) {
                b.setSelected(true);
                elegirHora(f);
            }
        }
        if (horas.isEmpty()) {
            panelHoras.add(Estilos.etiqueta("Sin horas libres", Font.PLAIN, 12f, Estilos.TEXTO_SUAVE));
        }
        pendiente = null;
        panelHoras.revalidate();
        panelHoras.repaint();
        elegirHora(horaElegida);
    }

    private void elegirHora(FranjaLibre f) {
        horaElegida = f;
        btnAgendar.setText(f == null ? "Agendar cita" : "Agendar cita · " + Formato.hora(f.hora()));
    }

    private void calcularCosto() {
        ItemCatalogo tipo = (ItemCatalogo) cboTipo.getSelectedItem();
        if (paciente == null || tipo == null) {
            lblCosto.setForeground(Estilos.TEXTO_SUAVE);
            lblCosto.setText("Busque al paciente para ver el costo.");
            return;
        }
        lblCosto.setForeground(Estilos.TEXTO);
        int idPaciente = paciente.idPersona();
        SegundoPlano.ejecutar(this, () -> costos.calcular(tipo.id(), idPaciente), (DetalleCosto d) ->
                lblCosto.setText("<html>Costo base " + Formato.pesos(d.costoBase())
                        + " &nbsp;·&nbsp; Descuento " + Formato.porcentaje(d.porcentajeDescuento())
                        + " &nbsp;·&nbsp; <b>Total " + Formato.pesos(d.total()) + "</b></html>"));
    }

    private void agendar() {
        ItemCatalogo tipo = (ItemCatalogo) cboTipo.getSelectedItem();
        if (paciente == null) {
            avisoAgendar.error("Primero busque al paciente por su documento.");
            return;
        }
        if (tipo == null || horaElegida == null) {
            avisoAgendar.error("Elija el tipo de consulta y una hora disponible.");
            return;
        }
        CitaNueva nueva = new CitaNueva(paciente.idPersona(), horaElegida.idMedico(), tipo.id(),
                horaElegida.fecha(), horaElegida.hora());
        String resumen = paciente.nombreCompleto() + " con " + horaElegida.medico() + ", "
                + Formato.fecha(nueva.fecha()) + " a las " + Formato.hora(nueva.hora());
        btnAgendar.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> citas.agendar(nueva), id -> {
            avisoAgendar.exito("Cita agendada: " + resumen + ". Queda programada.");   // HU-06 caso 1
            cargarMedicos();
            cargarDia();
        }, () -> btnAgendar.setEnabled(true));
    }

    // ---------- Citas del día ----------

    private void cargarDia() {
        LocalDate dia = txtDia.getFecha();
        SegundoPlano.ejecutar(this, () -> citas.citasDelDia(dia), lista -> {
            citasDelDia = new ArrayList<>(lista);
            pintarDia();
        });
    }

    private void pintarDia() {
        if (tabla.isEditing()) {
            tabla.getCellEditor().cancelCellEditing();
        }
        modelo.setRowCount(0);
        for (CitaResumen c : citasDelDia) {
            modelo.addRow(new Object[]{Formato.hora(c.hora()), new DosLineas(c.paciente(), c.tipoConsulta()),
                    Formato.nombreCorto(c.medico()), textoEstado(c.estado()), ""});
        }
    }

    private static String textoEstado(EstadoCita e) {
        return e == EstadoCita.NO_ASISTIO ? "no asistió" : e.valorBD();
    }

    /**
     * Botones de cada fila. Siguen las transiciones permitidas de EstadoCita (puedePasarA):
     * "Llegó" solo el día de la cita (HU-08 caso 1), "No asistió" cuando ya pasó la hora (HU-08 caso 3)
     * y "Cancelar" mientras siga programada (HU-07 caso 2). Las demás filas muestran "—".
     */
    private List<Accion> accionesDe(int fila) {
        CitaResumen c = citasDelDia.get(fila);
        List<Accion> acciones = new ArrayList<>();
        LocalDate dia = txtDia.getFecha();
        boolean esHoy = LocalDate.now().equals(dia);
        boolean yaPaso = dia.isBefore(LocalDate.now()) || (esHoy && c.hora().isBefore(LocalTime.now()));
        if (esHoy && c.estado().puedePasarA(EstadoCita.EN_CURSO)) {
            acciones.add(Accion.primaria("Llegó", () -> registrarLlegada(c)));
        }
        if (yaPaso && c.estado().puedePasarA(EstadoCita.NO_ASISTIO)) {
            acciones.add(Accion.secundaria("No asistió", () -> marcarNoAsistio(c)));
        }
        if (c.estado().puedePasarA(EstadoCita.CANCELADA)) {
            acciones.add(Accion.secundaria("Cancelar", () -> abrirCancelar(c)));
        }
        return acciones;
    }

    /** Cambia el estado de la fila en la lista (así se ve el cambio aunque el servicio aún sea de mentira). */
    private void cambiarEstado(CitaResumen c, EstadoCita nuevo) {
        citasDelDia.replaceAll(x -> x.idCita() == c.idCita()
                ? new CitaResumen(x.idCita(), x.hora(), x.paciente(), x.medico(), x.tipoConsulta(), nuevo) : x);
        pintarDia();
    }

    private void registrarLlegada(CitaResumen c) {
        SegundoPlano.ejecutar(this, () -> citas.registrarLlegada(c.idCita()), idAtencion -> {
            cambiarEstado(c, EstadoCita.EN_CURSO);
            avisoDia.exito("Llegada registrada a las " + Formato.hora(LocalTime.now()) + ". " + c.paciente()
                    + " queda en curso; la atención se abrió en Atención y caja.");
        });
    }

    private void marcarNoAsistio(CitaResumen c) {
        SegundoPlano.ejecutar(this, () -> {
            citas.marcarNoAsistio(c.idCita());
            return null;
        }, x -> {
            cambiarEstado(c, EstadoCita.NO_ASISTIO);
            avisoDia.info("La cita de " + c.paciente() + " quedó como no asistió.");
        });
    }

    private void abrirCancelar(CitaResumen c) {
        citaACancelar = c;
        lblCancelar.setText("Cancelar cita de las " + Formato.hora(c.hora()) + " · " + c.paciente());
        txtMotivo.setText("");
        tarjetaCancelar.setVisible(true);
        avisoDia.ocultar();
        revalidate();
        txtMotivo.requestFocusInWindow();
    }

    private void cerrarCancelar() {
        citaACancelar = null;
        tarjetaCancelar.setVisible(false);
        revalidate();
    }

    private void confirmarCancelacion() {
        CitaResumen c = citaACancelar;
        if (c == null) {
            return;
        }
        String texto = txtMotivo.getText().trim();
        SegundoPlano.ejecutar(this, () -> {
            citas.cancelar(c.idCita(), texto);                                 // HU-07 casos 1 y 3
            return null;
        }, x -> {
            cerrarCancelar();
            cambiarEstado(c, EstadoCita.CANCELADA);
            avisoDia.exito("Cita cancelada. El horario de las " + Formato.hora(c.hora()) + " quedó libre.");
        });
    }
}
