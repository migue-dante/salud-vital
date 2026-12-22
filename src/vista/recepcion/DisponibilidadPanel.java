package vista.recepcion;

import modelo.ItemCatalogo;
import vista.comun.Boton;
import vista.comun.BotonHora;
import vista.comun.CampoFecha;
import vista.comun.Estilos;
import vista.comun.Pantalla;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista de disponibilidad de médicos (HU-02): una tarjeta por médico con sus horas libres, como el mockup.
 * Los eventos y la lógica están en controlador.ControladorDisponibilidad.
 */
public class DisponibilidadPanel extends Pantalla {
    private final JComboBox<ItemCatalogo> cboEspecialidad = new JComboBox<>();
    private final CampoFecha txtFecha = new CampoFecha(LocalDate.now().plusDays(1));
    private final Boton btnConsultar = Boton.oscuro("Consultar");
    private final JLabel lblResumen = Estilos.etiqueta(" ", Font.BOLD, 13f, Estilos.TEXTO);
    private final JPanel listaMedicos = new JPanel();
    private ButtonGroup grupoHoras = new ButtonGroup();      // solo una hora elegida a la vez

    private final JLabel lblMedico = Estilos.etiqueta("—", Font.BOLD, 13f, Estilos.TEXTO);
    private final JLabel lblFecha = Estilos.etiqueta("—", Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblHora = Estilos.etiqueta("—", Font.BOLD, 13f, Estilos.TURQUESA_TEXTO);
    private final Boton btnAgendar = Boton.primario("Agendar cita en esta franja");

    public DisponibilidadPanel() {
        super("Disponibilidad de médicos", "Busque médicos con espacio por especialidad y fecha (HU-02).");
        setCuerpo(Estilos.dosColumnas(armarResultados(), armarFranja(), 0.68));
        btnAgendar.setEnabled(false);
    }

    private JComponent armarResultados() {
        JPanel filtros = new JPanel(new BorderLayout(14, 0));
        filtros.setBackground(Color.WHITE);
        filtros.setBorder(Estilos.bordeTarjeta(16));
        JPanel campos = Estilos.rejilla(2,
                Estilos.campo("Especialidad", cboEspecialidad),
                Estilos.campo("Fecha", txtFecha));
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

    /** Borra las tarjetas de la consulta anterior y deja la franja sin elegir. */
    public void limpiarResultados(String resumen) {
        listaMedicos.removeAll();
        grupoHoras = new ButtonGroup();
        lblResumen.setText(resumen);
        limpiarFranja();
    }

    /**
     * Agrega la tarjeta de un médico con un botón por cada hora libre.
     * Devuelve los botones en el mismo orden de las horas, para que el controlador los escuche.
     */
    public List<BotonHora> agregarMedico(String medico, List<String> horas) {
        List<BotonHora> creados = new ArrayList<>();
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        botones.setOpaque(false);
        for (String hora : horas) {
            BotonHora b = new BotonHora(hora);
            grupoHoras.add(b);
            botones.add(b);
            creados.add(b);
        }
        JPanel datos = new JPanel();
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.setOpaque(false);
        datos.add(Estilos.etiqueta(medico, Font.BOLD, 15f, Estilos.AZUL));
        datos.add(Estilos.seccion("Horas libres (" + horas.size() + ")"));

        JPanel tarjeta = new JPanel(new BorderLayout(0, 0));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(Estilos.bordeTarjeta(14));
        tarjeta.add(datos, BorderLayout.NORTH);
        tarjeta.add(botones, BorderLayout.CENTER);
        listaMedicos.add(tarjeta);
        listaMedicos.add(Box.createVerticalStrut(10));
        return creados;
    }

    /** Tarjeta punteada cuando nadie tiene espacio (HU-02 caso 2). */
    public void agregarSinMedicos(String especialidad) {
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
        listaMedicos.add(tarjeta);
    }

    /** Después de agregar las tarjetas: vuelve a acomodar la lista. */
    public void terminarResultados() {
        listaMedicos.revalidate();
        listaMedicos.repaint();
    }

    public void mostrarFranja(String medico, String fecha, String hora) {
        lblMedico.setText(medico);
        lblFecha.setText(fecha);
        lblHora.setText(hora);
        btnAgendar.setEnabled(true);
    }

    public void limpiarFranja() {
        grupoHoras.clearSelection();
        lblMedico.setText("—");
        lblFecha.setText("—");
        lblHora.setText("—");
        btnAgendar.setEnabled(false);
    }

    public void setResumen(String texto) {
        lblResumen.setText(texto);
    }

    public JComboBox<ItemCatalogo> getCboEspecialidad() {
        return cboEspecialidad;
    }

    public CampoFecha getTxtFecha() {
        return txtFecha;
    }

    public Boton getBtnConsultar() {
        return btnConsultar;
    }

    public Boton getBtnAgendar() {
        return btnAgendar;
    }
}
