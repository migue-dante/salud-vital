package vista.recepcion;

import modelo.Catalogo;
import modelo.FranjaLibre;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import servicio.MedicoService;
import util.Formato;
import util.Validador;
import vista.comun.Boton;
import vista.comun.BotonHora;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Disponibilidad de médicos (HU-02): una tarjeta por médico con sus horas libres, como el mockup.
 * Al elegir una hora, "Agendar cita en esta franja" lleva la franja a la pantalla de Citas.
 */
public class DisponibilidadPanel extends Pantalla {
    private final MedicoService medicos = new MedicoService();
    private final CatalogoService catalogos = new CatalogoService();
    private final BiConsumer<ItemCatalogo, FranjaLibre> alAgendar;
    private ItemCatalogo especialidadConsultada;

    private final JComboBox<ItemCatalogo> cboEspecialidad = new JComboBox<>();
    private final JTextField txtFecha = new JTextField(LocalDate.now().plusDays(1).toString());
    private final Boton btnConsultar = Boton.oscuro("Consultar");
    private final JLabel lblResumen = Estilos.etiqueta(" ", Font.BOLD, 13f, Estilos.TEXTO);
    private final JPanel listaMedicos = new JPanel();
    private ButtonGroup grupoHoras = new ButtonGroup();      // solo una hora elegida a la vez

    private final JLabel lblMedico = Estilos.etiqueta("—", Font.BOLD, 13f, Estilos.TEXTO);
    private final JLabel lblFecha = Estilos.etiqueta("—", Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblHora = Estilos.etiqueta("—", Font.BOLD, 13f, Estilos.TURQUESA_TEXTO);
    private final Boton btnAgendar = Boton.primario("Agendar cita en esta franja");
    private FranjaLibre elegida;

    public DisponibilidadPanel(BiConsumer<ItemCatalogo, FranjaLibre> alAgendar) {
        super("Disponibilidad de médicos", "Busque médicos con espacio por especialidad y fecha (HU-02).");
        this.alAgendar = alAgendar;
        setCuerpo(Estilos.dosColumnas(armarResultados(), armarFranja(), 0.68));

        btnConsultar.addActionListener(e -> consultar());
        btnAgendar.setEnabled(false);
        btnAgendar.addActionListener(e -> this.alAgendar.accept(especialidadConsultada, elegida));
    }

    @Override
    public void alMostrar() {
        if (cboEspecialidad.getItemCount() == 0) {
            SegundoPlano.ejecutar(this, () -> catalogos.listarActivos(Catalogo.ESPECIALIDAD), lista -> {
                lista.forEach(cboEspecialidad::addItem);
                consultar();
            });
        }
    }

    private JComponent armarResultados() {
        JPanel filtros = new JPanel(new BorderLayout(14, 0));
        filtros.setBackground(Color.WHITE);
        filtros.setBorder(Estilos.bordeTarjeta(16));
        JPanel campos = Estilos.rejilla(2,
                Estilos.campo("Especialidad", cboEspecialidad),
                Estilos.campo("Fecha (AAAA-MM-DD)", txtFecha));
        JPanel boton = new JPanel(new BorderLayout());
        boton.setOpaque(false);
        boton.add(btnConsultar, BorderLayout.SOUTH);
        filtros.add(campos, BorderLayout.CENTER);
        filtros.add(boton, BorderLayout.EAST);

        listaMedicos.setLayout(new BoxLayout(listaMedicos, BoxLayout.Y_AXIS));
        listaMedicos.setOpaque(false);
        JScrollPane scroll = Estilos.scrollVertical(listaMedicos);

        JPanel arriba = new JPanel(new BorderLayout(0, 12));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(lblResumen, BorderLayout.SOUTH);

        JPanel izquierda = new JPanel(new BorderLayout(0, 12));
        izquierda.setOpaque(false);
        izquierda.add(arriba, BorderLayout.NORTH);
        izquierda.add(scroll, BorderLayout.CENTER);
        return izquierda;
    }

    private JComponent armarFranja() {
        JPanel datos = new JPanel(new GridLayout(3, 2, 10, 8));
        datos.setOpaque(false);
        datos.setAlignmentX(Component.LEFT_ALIGNMENT);
        datos.add(Estilos.etiqueta("Médico", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
        datos.add(lblMedico);
        datos.add(Estilos.etiqueta("Fecha", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
        datos.add(lblFecha);
        datos.add(Estilos.etiqueta("Hora", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
        datos.add(lblHora);

        btnAgendar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnAgendar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.subtitulo("Franja elegida"));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(datos);
        tarjeta.add(Box.createVerticalStrut(18));
        tarjeta.add(btnAgendar);
        tarjeta.add(Estilos.ayuda("Solo salen médicos activos de la especialidad, con horario ese día "
                + "y sin cita ni turno a esa hora."));

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(tarjeta, BorderLayout.NORTH);
        return derecha;
    }

    private void consultar() {
        ItemCatalogo especialidad = (ItemCatalogo) cboEspecialidad.getSelectedItem();
        LocalDate fecha = Validador.fecha(txtFecha.getText());
        if (especialidad == null || fecha == null) {
            lblResumen.setText("Elija una especialidad y escriba una fecha válida (AAAA-MM-DD).");
            return;
        }
        btnConsultar.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> medicos.disponibles(especialidad.id(), fecha),
                franjas -> {
                    especialidadConsultada = especialidad;
                    mostrar(franjas, especialidad.nombre(), fecha);
                },
                () -> btnConsultar.setEnabled(true));
    }

    /** Agrupa las franjas por médico y pinta una tarjeta por cada uno. */
    private void mostrar(List<FranjaLibre> franjas, String especialidad, LocalDate fecha) {
        listaMedicos.removeAll();
        grupoHoras = new ButtonGroup();
        elegir(null);
        Map<Integer, List<FranjaLibre>> porMedico = new LinkedHashMap<>();
        for (FranjaLibre f : franjas) {
            porMedico.computeIfAbsent(f.idMedico(), k -> new java.util.ArrayList<>()).add(f);
        }
        if (porMedico.isEmpty()) {                                  // HU-02 caso 2
            lblResumen.setText("Sin médicos disponibles · " + Formato.fecha(fecha));
            listaMedicos.add(tarjetaVacia(especialidad));
        } else {
            lblResumen.setText(porMedico.size() + " médicos con espacio · " + Formato.fecha(fecha));
            for (List<FranjaLibre> horas : porMedico.values()) {
                listaMedicos.add(tarjetaMedico(horas));
                listaMedicos.add(Box.createVerticalStrut(10));
            }
        }
        listaMedicos.revalidate();
        listaMedicos.repaint();
    }

    private JComponent tarjetaMedico(List<FranjaLibre> horas) {
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        botones.setOpaque(false);
        for (FranjaLibre f : horas) {
            JToggleButton b = new BotonHora(Formato.hora(f.hora()));
            b.setFocusPainted(false);
            b.addActionListener(e -> elegir(f));
            grupoHoras.add(b);
            botones.add(b);
        }
        JPanel datos = new JPanel();
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.setOpaque(false);
        datos.add(Estilos.etiqueta(horas.get(0).medico(), Font.BOLD, 15f, Estilos.AZUL));
        datos.add(Estilos.seccion("Horas libres (" + horas.size() + ")"));

        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(Estilos.bordeTarjeta(14));
        tarjeta.add(datos, BorderLayout.NORTH);
        tarjeta.add(botones, BorderLayout.CENTER);
        return tarjeta;
    }

    private JComponent tarjetaVacia(String especialidad) {
        JPanel tarjeta = new JPanel(new BorderLayout(0, 6));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createDashedBorder(Estilos.BORDE_CAMPO, 4, 3),
                BorderFactory.createEmptyBorder(24, 20, 24, 20)));
        JLabel titulo = Estilos.etiqueta("No hay médicos disponibles en " + especialidad + " para esa fecha.",
                Font.BOLD, 15f, Estilos.AZUL);
        titulo.setHorizontalAlignment(JLabel.CENTER);
        JLabel ayuda = Estilos.etiqueta("Pruebe otra fecha o asigne un turno con otra especialidad.",
                Font.PLAIN, 13f, Estilos.TEXTO_SUAVE);
        ayuda.setHorizontalAlignment(JLabel.CENTER);
        tarjeta.add(titulo, BorderLayout.NORTH);
        tarjeta.add(ayuda, BorderLayout.CENTER);
        return tarjeta;
    }

    private void elegir(FranjaLibre f) {
        elegida = f;
        if (f == null) {
            grupoHoras.clearSelection();
        }
        lblMedico.setText(f == null ? "—" : f.medico());
        lblFecha.setText(f == null ? "—" : Formato.fecha(f.fecha()));
        lblHora.setText(f == null ? "—" : Formato.hora(f.hora()));
        btnAgendar.setEnabled(f != null);
    }
}
