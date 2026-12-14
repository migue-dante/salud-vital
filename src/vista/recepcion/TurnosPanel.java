package vista.recepcion;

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
import vista.comun.Accion;
import vista.comun.Aviso;
import vista.comun.DosLineas;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;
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
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Turnos sin cita (HU-09): asignar a la izquierda, turnos de hoy a la derecha. */
public class TurnosPanel extends Pantalla {
    private final TurnoService turnos = new TurnoService();
    private final CatalogoService catalogos = new CatalogoService();
    private final PacienteService pacientes = new PacienteService();
    private final Runnable irAAtencion;

    private final JTextField txtPaciente = new JTextField();
    private final JLabel lblPaciente = Estilos.ayuda("Busque al paciente por su documento.");
    private final JComboBox<ItemCatalogo> cboEspecialidad = new JComboBox<>();
    private final JComboBox<ItemCatalogo> cboTipo = new JComboBox<>();
    private final JPanel panelMedico = new JPanel();
    private final JLabel lblMedico = Estilos.etiqueta(" ", Font.BOLD, 15f, Estilos.TEXTO);
    private final JLabel lblLibre = Estilos.etiqueta(" ", Font.PLAIN, 12f, Estilos.TEXTO_SUAVE);
    private final Aviso aviso = new Aviso();
    private final Boton btnAsignar = Boton.primario("Asignar turno");

    // Como el mockup: la hora de llegada y el tipo van debajo del paciente, y las acciones en cada fila.
    private final DefaultTableModel modelo =
            TablaHelper.modeloConAcciones("N.º", "Paciente", "Médico", "Estado", "Acciones");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final JLabel lblConteo = Estilos.etiqueta(" ", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE);
    private final Aviso avisoLista = new Aviso();

    private PacienteResumen paciente;
    private FranjaLibre medicoLibre;
    private List<TurnoResumen> lista = new ArrayList<>();

    public TurnosPanel(Runnable irAAtencion) {
        super("Turnos sin cita", "Asigne un turno a quien llega sin cita y páselo a consulta (HU-09).");
        this.irAAtencion = irAAtencion;
        setCuerpo(Estilos.dosColumnas(armarAsignar(), armarLista(), 0.37));
    }

    @Override
    public void alMostrar() {
        if (cboEspecialidad.getItemCount() == 0) {
            SegundoPlano.ejecutar(this, () -> new Object[]{
                    catalogos.listarActivos(Catalogo.ESPECIALIDAD), catalogos.listarActivos(Catalogo.TIPO_CONSULTA)}, d -> {
                @SuppressWarnings("unchecked") List<ItemCatalogo> esp = (List<ItemCatalogo>) d[0];
                @SuppressWarnings("unchecked") List<ItemCatalogo> tipos = (List<ItemCatalogo>) d[1];
                esp.forEach(cboEspecialidad::addItem);
                tipos.forEach(cboTipo::addItem);
                buscarMedico();
            });
        }
        cargarLista();
    }

    private JComponent armarAsignar() {
        Boton btnBuscar = Boton.oscuro("Buscar");
        btnBuscar.addActionListener(e -> buscarPaciente());
        txtPaciente.addActionListener(e -> buscarPaciente());
        JPanel filaPaciente = new JPanel(new BorderLayout(8, 0));
        filaPaciente.setOpaque(false);
        filaPaciente.add(txtPaciente, BorderLayout.CENTER);
        filaPaciente.add(btnBuscar, BorderLayout.EAST);

        cboEspecialidad.addActionListener(e -> buscarMedico());
        btnAsignar.addActionListener(e -> asignar());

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
        TablaHelper.columnaDestacada(tabla, 0);
        TablaHelper.columnaDosLineas(tabla, 1);
        TablaHelper.columnaChip(tabla, 3);
        TablaHelper.columnaAcciones(tabla, 4, this::accionesDe);
        TablaHelper.anchos(tabla, 5, 36, 20, 13, 21);
        TablaHelper.minimo(tabla, 0, 50);
        TablaHelper.minimo(tabla, 4, 222);
        tabla.getColumnModel().getColumn(4).setMaxWidth(222);   // los botones no necesitan más; el resto va a paciente y médico
        TablaHelper.minimo(tabla, 3, 100);             // "En espera" cabe en menos que el mínimo general de chips

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.add(Estilos.subtitulo("Turnos de hoy"), BorderLayout.WEST);
        cabecera.add(lblConteo, BorderLayout.EAST);

        JPanel abajo = new JPanel();
        abajo.setLayout(new BoxLayout(abajo, BoxLayout.Y_AXIS));
        abajo.setOpaque(false);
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

    private void buscarPaciente() {
        String doc = txtPaciente.getText().trim();
        if (doc.isEmpty()) {
            lblPaciente.setText("Escriba el documento del paciente.");
            return;
        }
        SegundoPlano.ejecutar(this, () -> pacientes.buscarPorDocumento(doc), (Optional<PacienteResumen> p) -> {
            paciente = p.orElse(null);
            lblPaciente.setText(paciente == null
                    ? "No hay paciente con ese documento. Regístrelo en Pacientes."
                    : paciente.nombreCompleto() + " · " + paciente.categoria());
        });
    }

    /** Pregunta qué médico de la especialidad está libre ahora (HU-09 casos 1 y 2). */
    private void buscarMedico() {
        ItemCatalogo esp = (ItemCatalogo) cboEspecialidad.getSelectedItem();
        if (esp == null) {
            return;
        }
        aviso.ocultar();
        SegundoPlano.ejecutar(this, () -> turnos.medicoLibreAhora(esp.id()), (Optional<FranjaLibre> m) -> {
            medicoLibre = m.orElse(null);
            panelMedico.setVisible(medicoLibre != null);
            btnAsignar.setEnabled(medicoLibre != null);
            if (medicoLibre == null) {
                aviso.error("No hay médicos de " + esp.nombre() + " disponibles en este momento. "
                        + "No se puede asignar el turno.");
            } else {
                lblMedico.setText(medicoLibre.medico());
                lblLibre.setText("Libre hasta las " + Formato.hora(medicoLibre.hora()));
            }
            revalidate();
        });
    }

    private void asignar() {
        ItemCatalogo tipo = (ItemCatalogo) cboTipo.getSelectedItem();
        if (paciente == null) {
            aviso.error("Primero busque al paciente por su documento.");
            return;
        }
        if (medicoLibre == null || tipo == null) {
            aviso.error("Elija una especialidad con médico disponible y el tipo de consulta.");
            return;
        }
        TurnoNuevo nuevo = new TurnoNuevo(paciente.idPersona(), medicoLibre.idMedico(), tipo.id());
        String nombre = paciente.nombreCompleto();
        String medico = medicoLibre.medico();
        btnAsignar.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> turnos.asignar(nuevo), numero -> {
            aviso.exito("Turno " + numero + " asignado. " + nombre + " queda en espera con " + medico + ".");
            // Se agrega a la lista sin volver a consultar (igual que cambiarEstado). Con la BD real
            // también sirve cargarLista(), porque el turno ya quedó guardado.
            lista.add(new TurnoResumen(numero, numero, nombre, medico, tipo.nombre(), LocalTime.now(), "en espera"));
            pintarLista();
        }, () -> btnAsignar.setEnabled(medicoLibre != null));
    }

    private void cargarLista() {
        SegundoPlano.ejecutar(this, () -> turnos.delDia(LocalDate.now()), l -> {
            lista = new ArrayList<>(l);
            pintarLista();
        });
    }

    private void pintarLista() {
        if (tabla.isEditing()) {
            tabla.getCellEditor().cancelCellEditing();
        }
        modelo.setRowCount(0);
        for (TurnoResumen t : lista) {
            String detalle = "Llegó " + Formato.hora(t.horaAsignacion()) + " · " + t.tipoConsulta().toLowerCase();
            modelo.addRow(new Object[]{t.numTurno(), new DosLineas(t.paciente(), detalle),
                    Formato.nombreCorto(t.medico()), t.estado(), ""});
        }
        long enEspera = lista.stream().filter(t -> t.estado().equals("en espera")).count();
        lblConteo.setText(Formato.fecha(LocalDate.now()) + " · " + enEspera + " en espera");
    }

    /** Solo un turno "en espera" se puede pasar a consulta o cancelar; los demás muestran "—". */
    private List<Accion> accionesDe(int fila) {
        TurnoResumen t = lista.get(fila);
        if (!t.estado().equals("en espera")) {
            return List.of();
        }
        return List.of(Accion.primaria("Pasar a consulta", () -> pasarAConsulta(t)),
                Accion.secundaria("Cancelar", () -> cancelar(t)));
    }

    private void cambiarEstado(TurnoResumen t, String estado) {
        lista.replaceAll(x -> x.idTurno() == t.idTurno() ? new TurnoResumen(x.idTurno(), x.numTurno(), x.paciente(),
                x.medico(), x.tipoConsulta(), x.horaAsignacion(), estado) : x);
        pintarLista();
    }

    private void pasarAConsulta(TurnoResumen t) {
        SegundoPlano.ejecutar(this, () -> turnos.iniciarAtencion(t.idTurno()), idAtencion -> {
            cambiarEstado(t, "atendido");
            irAAtencion.run();                          // la atención nueva se ve en Atención y caja
        });
    }

    private void cancelar(TurnoResumen t) {
        SegundoPlano.ejecutar(this, () -> {
            turnos.cancelar(t.idTurno());
            return null;
        }, x -> {
            cambiarEstado(t, "cancelado");
            avisoLista.info("Turno " + t.numTurno() + " cancelado.");
        });
    }
}
