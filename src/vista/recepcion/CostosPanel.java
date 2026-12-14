package vista.recepcion;

import modelo.Catalogo;
import modelo.ConvenioResumen;
import modelo.DescuentoConvenio;
import modelo.DetalleCosto;
import modelo.ItemCatalogo;
import modelo.PacienteResumen;
import servicio.CatalogoService;
import servicio.ConvenioService;
import servicio.CostoService;
import servicio.PacienteService;
import util.Formato;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.DosLineas;
import vista.comun.Chip;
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
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Costos y descuentos (HU-03) y cálculo del costo total para un paciente (HU-04). */
public class CostosPanel extends Pantalla {
    private final CatalogoService catalogos = new CatalogoService();
    private final ConvenioService convenios = new ConvenioService();
    private final CostoService costos = new CostoService();
    private final PacienteService pacientes = new PacienteService();
    private final Runnable irAPacientes;

    private final DefaultTableModel modeloTipos = TablaHelper.modeloSoloLectura("Tipo de consulta", "Costo vigente");
    private final DefaultTableModel modeloConvenios =
            TablaHelper.modeloSoloLectura("Convenio", "Descuento", "Aplica a", "Vence", "Estado");

    private final JTextField txtDocumento = new JTextField();
    private final JComboBox<ItemCatalogo> cboTipo = new JComboBox<>();
    private final JPanel panelPaciente = new JPanel(new BorderLayout(10, 0));
    private final JLabel lblPaciente = Estilos.etiqueta(" ", Font.BOLD, 14f, Estilos.TEXTO);
    private final Chip chipCategoria = new Chip();
    private final JLabel lblBase = valor();
    private final JLabel lblDescuentoTexto = Estilos.etiqueta("Descuento", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE);
    private final JLabel lblDescuento = valor();
    private final JLabel lblTotal = Estilos.etiqueta(" ", Font.BOLD, 22f, Estilos.AZUL);
    private final JPanel panelDesglose = new JPanel(new GridLayout(3, 2, 8, 8));
    private final Aviso aviso = new Aviso();
    private final Boton btnIrAPacientes = Boton.secundario("Ir a Pacientes");
    private PacienteResumen paciente;

    public CostosPanel(Runnable irAPacientes) {
        super("Costos y descuentos", "Consulte tarifas y convenios, y calcule lo que paga un paciente (HU-03 y HU-04).");
        this.irAPacientes = irAPacientes;
        setCuerpo(Estilos.dosColumnas(armarTablas(), armarCalculadora(), 0.62));
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    private JComponent armarTablas() {
        JTable tablaTipos = TablaHelper.tabla(modeloTipos);
        TablaHelper.columnaDerecha(tablaTipos, 1);
        JTable tablaConvenios = TablaHelper.tabla(modeloConvenios);
        TablaHelper.columnaDosLineas(tablaConvenios, 0);   // nombre del convenio y, debajo, la empresa
        TablaHelper.columnaChip(tablaConvenios, 4);
        TablaHelper.anchos(tablaConvenios, 34, 11, 22, 15, 18);
        TablaHelper.minimo(tablaConvenios, 1, 84);
        TablaHelper.minimo(tablaConvenios, 3, 88);

        JScrollPane scrollTipos = TablaHelper.conScroll(tablaTipos);
        scrollTipos.setPreferredSize(new Dimension(300, 36 + 5 * 35));   // encabezado + unas 5 filas
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setOpaque(false);
        p.add(conTitulo("Costo por tipo de consulta", scrollTipos, null), BorderLayout.NORTH);
        p.add(conTitulo("Descuentos por convenio", TablaHelper.conScroll(tablaConvenios),
                "Un convenio vencido sigue en la lista, pero su descuento ya no se aplica (HU-03 caso 3)."),
                BorderLayout.CENTER);
        return p;
    }

    private static JComponent conTitulo(String titulo, JComponent contenido, String ayuda) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.add(Estilos.subtitulo(titulo), BorderLayout.NORTH);
        p.add(contenido, BorderLayout.CENTER);
        if (ayuda != null) {
            p.add(Estilos.ayuda(ayuda), BorderLayout.SOUTH);
        }
        return p;
    }

    private JComponent armarCalculadora() {
        Boton btnBuscar = Boton.oscuro("Buscar");
        btnBuscar.addActionListener(e -> buscarPaciente());
        txtDocumento.addActionListener(e -> buscarPaciente());
        cboTipo.addActionListener(e -> calcular());
        btnIrAPacientes.addActionListener(e -> irAPacientes.run());
        btnIrAPacientes.setVisible(false);

        JPanel filaDoc = new JPanel(new BorderLayout(8, 0));
        filaDoc.setOpaque(false);
        filaDoc.add(txtDocumento, BorderLayout.CENTER);
        filaDoc.add(btnBuscar, BorderLayout.EAST);

        panelPaciente.setBackground(Color.WHITE);
        panelPaciente.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Estilos.BORDE, 1, true),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        JPanel chip = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        chip.setOpaque(false);
        chip.add(chipCategoria);
        panelPaciente.add(lblPaciente, BorderLayout.CENTER);
        panelPaciente.add(chip, BorderLayout.EAST);
        panelPaciente.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelPaciente.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        panelPaciente.setVisible(false);

        panelDesglose.setBackground(Estilos.FONDO);
        panelDesglose.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        panelDesglose.add(Estilos.etiqueta("Costo base", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
        panelDesglose.add(lblBase);
        panelDesglose.add(lblDescuentoTexto);
        panelDesglose.add(lblDescuento);
        panelDesglose.add(Estilos.etiqueta("Total a pagar", Font.BOLD, 14f, Estilos.TEXTO));
        lblTotal.setHorizontalAlignment(JLabel.RIGHT);
        panelDesglose.add(lblTotal);
        panelDesglose.setAlignmentX(Component.LEFT_ALIGNMENT);
        panelDesglose.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        panelDesglose.setVisible(false);

        btnIrAPacientes.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.subtitulo("Calcular costo total"));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(Estilos.campo("Documento del paciente", filaDoc));
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(Estilos.campo("Tipo de consulta", cboTipo));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(panelPaciente);
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(panelDesglose);
        tarjeta.add(aviso);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(btnIrAPacientes);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(tarjeta, BorderLayout.NORTH);
        return derecha;
    }

    private static JLabel valor() {
        JLabel l = Estilos.etiqueta(" ", Font.PLAIN, 13f, Estilos.TEXTO);
        l.setHorizontalAlignment(JLabel.RIGHT);
        return l;
    }

    /** Llena las dos tablas: tipos de consulta con su costo y convenios con su descuento y estado. */
    private void cargar() {
        SegundoPlano.ejecutar(this, () -> {
            List<ItemCatalogo> tipos = catalogos.listarActivos(Catalogo.TIPO_CONSULTA);
            List<Object[]> filasConvenios = new ArrayList<>();
            LocalDate hoy = LocalDate.now();
            for (ConvenioResumen c : convenios.listar()) {
                List<DescuentoConvenio> ds = convenios.descuentos(c.idConvenio());
                String porcentajes = ds.stream().map(d -> Formato.porcentaje(d.porcentaje()))
                        .distinct().collect(Collectors.joining(", "));
                String aplica = ds.size() == tipos.size() ? "Todas" : ds.stream()
                        .map(DescuentoConvenio::tipoConsulta).collect(Collectors.joining(", "));
                filasConvenios.add(new Object[]{new DosLineas(c.nombre(), c.empresa()), porcentajes, aplica,
                        Formato.fecha(c.fechaFin()), c.estado(hoy)});
            }
            return new Object[]{tipos, filasConvenios};
        }, datos -> {
            @SuppressWarnings("unchecked") List<ItemCatalogo> tipos = (List<ItemCatalogo>) datos[0];
            @SuppressWarnings("unchecked") List<Object[]> filas = (List<Object[]>) datos[1];
            modeloTipos.setRowCount(0);
            Object elegido = cboTipo.getSelectedItem();
            cboTipo.removeAllItems();
            for (ItemCatalogo t : tipos) {
                modeloTipos.addRow(new Object[]{t.nombre(), Formato.pesos(new BigDecimal(t.detalle()))});
                cboTipo.addItem(t);
            }
            if (elegido != null) {
                cboTipo.setSelectedItem(elegido);
            }
            modeloConvenios.setRowCount(0);
            filas.forEach(modeloConvenios::addRow);
        });
    }

    private void buscarPaciente() {
        String doc = txtDocumento.getText().trim();
        if (doc.isEmpty()) {
            aviso.alerta("Escriba el documento del paciente.");
            return;
        }
        SegundoPlano.ejecutar(this, () -> pacientes.buscarPorDocumento(doc), (Optional<PacienteResumen> p) -> {
            paciente = p.orElse(null);
            if (paciente == null) {                                           // HU-04 caso 3
                panelPaciente.setVisible(false);
                panelDesglose.setVisible(false);
                aviso.alerta("No hay ningún paciente con el documento " + doc
                        + ". Regístrelo primero para poder calcular el costo.");
                btnIrAPacientes.setVisible(true);
                return;
            }
            aviso.ocultar();
            btnIrAPacientes.setVisible(false);
            lblPaciente.setText(paciente.nombreCompleto());
            chipCategoria.setTexto(paciente.categoria().toString());   // CORRECCIÓN ENTREGA 1 (obs. 3): ahora es SubtipoPaciente
            panelPaciente.setVisible(true);
            calcular();
        });
    }

    /** Pide el costo al servicio y muestra base, descuento y total (HU-04 casos 1 y 2). */
    private void calcular() {
        ItemCatalogo tipo = (ItemCatalogo) cboTipo.getSelectedItem();
        if (paciente == null || tipo == null) {
            return;
        }
        int idPaciente = paciente.idPersona();
        SegundoPlano.ejecutar(this, () -> costos.calcular(tipo.id(), idPaciente), (DetalleCosto d) -> {
            lblBase.setText(Formato.pesos(d.costoBase()));
            boolean hayDescuento = d.porcentajeDescuento().signum() > 0;
            lblDescuentoTexto.setText(hayDescuento
                    ? "Descuento convenio (" + Formato.porcentaje(d.porcentajeDescuento()) + ")"
                    : "Sin descuento · paciente " + paciente.categoria());
            lblDescuento.setText(hayDescuento ? "− " + Formato.pesos(d.valorDescuento()) : "$ 0");
            lblDescuento.setForeground(hayDescuento ? new Color(0x05595C) : Estilos.TEXTO_SUAVE);
            lblTotal.setText(Formato.pesos(d.total()));
            panelDesglose.setVisible(true);
            revalidate();
        });
    }
}
