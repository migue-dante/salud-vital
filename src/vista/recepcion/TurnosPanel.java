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
import vista.comun.Aviso;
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

    private final DefaultTableModel modelo =
            TablaHelper.modeloSoloLectura("N.º", "Paciente", "Médico", "Tipo", "Llegó", "Estado");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Boton btnPasar = Boton.primario("Pasar a consulta");
    private final Boton btnCancelar = Boton.secundario("Cancelar turno");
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
        TablaHelper.columnaChip(tabla, 5);
        TablaHelper.anchos(tabla, 4, 28, 24, 24, 6, 14);
        TablaHelper.minimo(tabla, 0, 46);
        TablaHelper.minimo(tabla, 4, 62);
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarBotones());
        btnPasar.addActionListener(e -> pasarAConsulta());
        btnCancelar.addActionListener(e -> cancelar());
        actualizarBotones();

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
                    : paciente.getNombreCompleto() + " · " + paciente.getCategoria());
        });
    }

    /** Pregunta qué médico de la especialidad está libre ahora (HU-09 casos 1 y 2). */
    private void buscarMedico() {
        ItemCatalogo esp = (ItemCatalogo) cboEspecialidad.getSelectedItem();
        if (esp == null) {
            return;
        }
        aviso.ocultar();
        SegundoPlano.ejecutar(this, () -> turnos.medicoLibreAhora(esp.getId()), (Optional<FranjaLibre> m) -> {
            medicoLibre = m.orElse(null);
            panelMedico.setVisible(medicoLibre != null);
            btnAsignar.setEnabled(medicoLibre != null);
            if (medicoLibre == null) {
                aviso.error("No hay médicos de " + esp.getNombre() + " disponibles en este momento. "
                        + "No se puede asignar el turno.");
            } else {
                lblMedico.setText(medicoLibre.getMedico());
                lblLibre.setText("Libre hasta las " + Formato.hora(medicoLibre.getHora()));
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
        TurnoNuevo nuevo = new TurnoNuevo(paciente.getIdPersona(), medicoLibre.getIdMedico(), tipo.getId());
        String nombre = paciente.getNombreCompleto();
        String medico = medicoLibre.getMedico();
        btnAsignar.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> turnos.asignar(nuevo), numero -> {
            aviso.exito("Turno " + numero + " asignado. " + nombre + " queda en espera con " + medico + ".");
            // Se agrega a la lista sin volver a consultar (igual que cambiarEstado). Con la BD real
            // también sirve cargarLista(), porque el turno ya quedó guardado.
            lista.add(new TurnoResumen(numero, numero, nombre, medico, tipo.getNombre(), LocalTime.now(), "en espera"));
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
        modelo.setRowCount(0);
        for (TurnoResumen t : lista) {
            modelo.addRow(new Object[]{t.getNumTurno(), t.getPaciente(), t.getMedico(), t.getTipoConsulta(),
                    Formato.hora(t.getHoraAsignacion()), t.getEstado()});
        }
        long enEspera = lista.stream().filter(t -> t.getEstado().equals("en espera")).count();
        lblConteo.setText(Formato.fecha(LocalDate.now()) + " · " + enEspera + " en espera");
        actualizarBotones();
    }

    private TurnoResumen turnoElegido() {
        int fila = TablaHelper.filaModelo(tabla);
        return fila < 0 ? null : lista.get(fila);
    }

    private void actualizarBotones() {
        TurnoResumen t = turnoElegido();
        boolean enEspera = t != null && t.getEstado().equals("en espera");
        btnPasar.setEnabled(enEspera);
        btnCancelar.setEnabled(enEspera);
    }

    private void cambiarEstado(TurnoResumen t, String estado) {
        lista.replaceAll(x -> x.getIdTurno() == t.getIdTurno() ? new TurnoResumen(x.getIdTurno(), x.getNumTurno(), x.getPaciente(),
                x.getMedico(), x.getTipoConsulta(), x.getHoraAsignacion(), estado) : x);
        pintarLista();
    }

    private void pasarAConsulta() {
        TurnoResumen t = turnoElegido();
        SegundoPlano.ejecutar(this, () -> turnos.iniciarAtencion(t.getIdTurno()), idAtencion -> {
            cambiarEstado(t, "atendido");
            irAAtencion.run();                          // la atención nueva se ve en Atención y caja
        });
    }

    private void cancelar() {
        TurnoResumen t = turnoElegido();
        SegundoPlano.ejecutar(this, () -> {
            turnos.cancelar(t.getIdTurno());
            return null;
        }, x -> {
            cambiarEstado(t, "cancelado");
            avisoLista.info("Turno " + t.getNumTurno() + " cancelado.");
        });
    }
}
