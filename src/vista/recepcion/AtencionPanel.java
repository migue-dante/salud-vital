package vista.recepcion;

import modelo.AtencionActiva;
import modelo.Cargo;
import modelo.Catalogo;
import modelo.DetalleCosto;
import modelo.FacturaPendiente;
import modelo.ItemCatalogo;
import modelo.PacienteResumen;
import servicio.AtencionService;
import servicio.CatalogoService;
import servicio.CostoService;
import servicio.FacturaService;
import servicio.PacienteService;
import util.Formato;
import util.Validador;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Chip;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.Segmentado;
import vista.comun.SegundoPlano;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Atención y caja (HU-10 a HU-12): cargar servicios, cerrar la atención, cobrar o dejar la deuda. */
public class AtencionPanel extends Pantalla {
    private final AtencionService atenciones = new AtencionService();
    private final CatalogoService catalogos = new CatalogoService();
    private final CostoService costos = new CostoService();
    private final FacturaService facturas = new FacturaService();
    private final PacienteService pacientes = new PacienteService();

    // Encabezado
    private final JComboBox<AtencionActiva> cboAtencion = new JComboBox<>();
    private final JLabel lblPaciente = Estilos.etiqueta("Sin atenciones abiertas", Font.BOLD, 16f, Estilos.AZUL);
    private final JLabel lblConsulta = dato();
    private final JLabel lblMedico = dato();
    private final JLabel lblInicio = Estilos.etiqueta(" ", Font.PLAIN, 12f, Estilos.TEXTO_SUAVE);
    private final Chip chipCategoria = new Chip();

    // Servicios
    private final JComboBox<ItemCatalogo> cboServicio = new JComboBox<>();
    private final JSpinner spnCantidad = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
    private final Boton btnAgregar = Boton.oscuro("Agregar");
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Servicio", "Cant.", "Precio", "Subtotal");
    private final JLabel lblTotalServicios = Estilos.etiqueta(" ", Font.BOLD, 13f, Estilos.TEXTO);
    private final JTextField txtFin = new JTextField(5);
    private final Boton btnFin = Boton.oscuro("Registrar fin de la atención");
    private final Aviso avisoServicios = new Aviso();

    // Cobro
    private final JLabel lblConsultaTexto = Estilos.etiqueta("Consulta", Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblConsultaValor = derecha(Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblDescuentoTexto = Estilos.etiqueta("Descuento", Font.PLAIN, 13f, new Color(0x05595C));
    private final JLabel lblDescuentoValor = derecha(Font.PLAIN, 13f, new Color(0x05595C));
    private final JLabel lblServiciosValor = derecha(Font.PLAIN, 13f, Estilos.TEXTO);
    private final JLabel lblTotal = derecha(Font.BOLD, 24f, Estilos.AZUL);
    private final Segmentado segMetodo = new Segmentado("Efectivo", "Tarjeta", "Transferencia");
    private final Boton btnPagar = Boton.primario("Pagar ahora");
    private final Boton btnPendiente = Boton.secundario("Dejar pendiente");
    private final Aviso avisoCobro = new Aviso();

    private final Set<Integer> facturadas = new HashSet<>();   // atenciones ya cobradas en esta sesión
    private List<Cargo> cargos = List.of();
    private BigDecimal totalAPagar = BigDecimal.ZERO;
    private String exitoPendiente;          // mensaje de cobro que se muestra después de recargar la lista
    private boolean llenando;               // mientras se llena el combo no se reacciona a sus eventos

    public AtencionPanel() {
        super("Atención y caja", "Cargue los servicios de la atención, registre la hora de fin y cobre (HU-10 a HU-12).");
        JPanel cuerpo = new JPanel(new BorderLayout(0, 18));
        cuerpo.setOpaque(false);
        cuerpo.add(armarEncabezado(), BorderLayout.NORTH);
        cuerpo.add(Estilos.dosColumnas(armarServicios(), armarCobro(), 0.6), BorderLayout.CENTER);
        setCuerpo(cuerpo);
    }

    @Override
    public void alMostrar() {
        if (cboServicio.getItemCount() == 0) {
            SegundoPlano.ejecutar(this, () -> catalogos.listarActivos(Catalogo.SERVICIO_ADICIONAL),
                    lista -> lista.forEach(cboServicio::addItem));
        }
        cargarAtenciones();
    }

    private static JLabel dato() {
        return Estilos.etiqueta(" ", Font.PLAIN, 13f, Estilos.TEXTO);
    }

    private static JLabel derecha(int estilo, float tamano, Color color) {
        JLabel l = Estilos.etiqueta(" ", estilo, tamano, color);
        l.setHorizontalAlignment(JLabel.RIGHT);
        return l;
    }

    private static JPanel fila(JLabel texto, JLabel valor) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.add(texto, BorderLayout.CENTER);
        p.add(valor, BorderLayout.EAST);
        return p;
    }

    private static JComponent par(String rotulo, JComponent valor) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.add(Estilos.etiqueta(rotulo, Font.PLAIN, 12f, Estilos.TEXTO_SUAVE));
        p.add(valor);
        return p;
    }

    // ---------- Armado ----------

    private JComponent armarEncabezado() {
        JPanel nombre = new JPanel();
        nombre.setLayout(new BoxLayout(nombre, BoxLayout.Y_AXIS));
        nombre.setOpaque(false);
        JPanel conChip = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));   // nombre y categoría en una línea
        conChip.setOpaque(false);
        conChip.setAlignmentX(Component.LEFT_ALIGNMENT);
        conChip.add(lblPaciente);
        conChip.add(Box.createHorizontalStrut(10));
        conChip.add(chipCategoria);
        nombre.add(Estilos.etiqueta("ATENCIÓN EN CURSO", Font.BOLD, 11f, Estilos.TURQUESA_TEXTO));
        nombre.add(conChip);
        nombre.add(lblInicio);

        JPanel datos = new JPanel(new FlowLayout(FlowLayout.LEFT, 28, 0));
        datos.setOpaque(false);
        datos.add(nombre);
        datos.add(par("Consulta", lblConsulta));
        datos.add(par("Médico", lblMedico));

        cboAtencion.addActionListener(e -> {
            if (!llenando) {
                mostrarAtencion();
            }
        });
        JPanel selector = new JPanel(new BorderLayout());
        selector.setOpaque(false);
        selector.add(Estilos.campo("Cambiar de atención", cboAtencion), BorderLayout.NORTH);
        cboAtencion.setPreferredSize(new Dimension(220, 30));

        JPanel tarjeta = new JPanel(new BorderLayout(16, 0));
        tarjeta.setBackground(Color.WHITE);
        tarjeta.setBorder(Estilos.bordeTarjeta(14));
        tarjeta.add(datos, BorderLayout.CENTER);
        tarjeta.add(selector, BorderLayout.EAST);
        return tarjeta;
    }

    private JComponent armarServicios() {
        btnAgregar.addActionListener(e -> agregarCargo());
        JPanel barra = new JPanel(new BorderLayout(10, 0));
        barra.setBackground(Color.WHITE);
        barra.setBorder(Estilos.bordeTarjeta(12));
        JPanel campos = new JPanel(new BorderLayout(10, 0));
        campos.setOpaque(false);
        campos.add(Estilos.campo("Servicio", cboServicio), BorderLayout.CENTER);
        campos.add(Estilos.campo("Cantidad", spnCantidad), BorderLayout.EAST);
        JPanel boton = new JPanel(new BorderLayout());
        boton.setOpaque(false);
        boton.add(btnAgregar, BorderLayout.SOUTH);
        barra.add(campos, BorderLayout.CENTER);
        barra.add(boton, BorderLayout.EAST);

        JTable tabla = TablaHelper.tabla(modelo);
        TablaHelper.columnaDerecha(tabla, 1);
        TablaHelper.columnaDerecha(tabla, 2);
        TablaHelper.columnaDerecha(tabla, 3);
        TablaHelper.anchos(tabla, 40, 14, 22, 24);
        TablaHelper.minimo(tabla, 1, 58);

        JPanel tablaConTotal = new JPanel(new BorderLayout(0, 6));
        tablaConTotal.setOpaque(false);
        tablaConTotal.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        lblTotalServicios.setHorizontalAlignment(JLabel.RIGHT);
        tablaConTotal.add(lblTotalServicios, BorderLayout.SOUTH);

        btnFin.addActionListener(e -> registrarFin());
        JPanel hora = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        hora.setOpaque(false);
        hora.add(Estilos.etiqueta("Hora de fin (HH:mm)", Font.BOLD, 12f, Estilos.TEXTO));
        hora.add(txtFin);
        JPanel fin = new JPanel(new BorderLayout(10, 0));       // el botón nunca se corta
        fin.setBackground(Color.WHITE);
        fin.setBorder(Estilos.bordeTarjeta(12));
        fin.add(hora, BorderLayout.CENTER);
        fin.add(btnFin, BorderLayout.EAST);

        JPanel abajo = new JPanel();
        abajo.setLayout(new BoxLayout(abajo, BoxLayout.Y_AXIS));
        abajo.setOpaque(false);
        fin.setAlignmentX(Component.LEFT_ALIGNMENT);
        abajo.add(fin);
        abajo.add(Box.createVerticalStrut(8));
        abajo.add(avisoServicios);

        JPanel arriba = new JPanel(new BorderLayout(0, 10));
        arriba.setOpaque(false);
        arriba.add(Estilos.subtitulo("Servicios adicionales"), BorderLayout.NORTH);
        arriba.add(barra, BorderLayout.CENTER);

        JPanel izquierda = new JPanel(new BorderLayout(0, 12));
        izquierda.setOpaque(false);
        izquierda.add(arriba, BorderLayout.NORTH);
        izquierda.add(tablaConTotal, BorderLayout.CENTER);
        izquierda.add(abajo, BorderLayout.SOUTH);
        return izquierda;
    }

    private JComponent armarCobro() {
        JPanel desglose = new JPanel(new GridLayout(0, 1, 0, 8));    // una fila por concepto: texto | valor
        desglose.setOpaque(false);
        desglose.setAlignmentX(Component.LEFT_ALIGNMENT);
        desglose.add(fila(lblConsultaTexto, lblConsultaValor));
        desglose.add(fila(lblDescuentoTexto, lblDescuentoValor));
        desglose.add(fila(Estilos.etiqueta("Servicios adicionales", Font.PLAIN, 13f, Estilos.TEXTO), lblServiciosValor));
        JPanel total = fila(Estilos.etiqueta("Total a pagar", Font.BOLD, 14f, Estilos.TEXTO), lblTotal);
        total.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Estilos.BORDE),
                BorderFactory.createEmptyBorder(8, 0, 0, 0)));
        total.setAlignmentX(Component.LEFT_ALIGNMENT);
        desglose.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        total.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        for (Boton b : new Boton[]{btnPagar, btnPendiente}) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        }
        btnPagar.addActionListener(e -> facturar(true));
        btnPendiente.addActionListener(e -> facturar(false));
        Boton btnDeuda = Boton.secundario("Cobrar una deuda anterior…");
        btnDeuda.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnDeuda.addActionListener(e -> cobrarDeuda());

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.subtitulo("Resumen de pago"));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(desglose);
        tarjeta.add(Box.createVerticalStrut(10));
        tarjeta.add(total);
        tarjeta.add(Estilos.seccion("Método de pago"));
        tarjeta.add(segMetodo);
        tarjeta.add(Box.createVerticalStrut(16));
        tarjeta.add(btnPagar);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(btnPendiente);
        tarjeta.add(Box.createVerticalStrut(8));
        tarjeta.add(avisoCobro);
        tarjeta.add(Estilos.ayuda("Si se deja pendiente, queda como deuda del paciente y aparece como alerta "
                + "al agendar su próxima cita."));
        tarjeta.add(Box.createVerticalStrut(14));
        tarjeta.add(btnDeuda);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(tarjeta, BorderLayout.NORTH);
        return derecha;
    }

    // ---------- Lógica ----------

    private void cargarAtenciones() {
        SegundoPlano.ejecutar(this, atenciones::enCurso, lista -> {
            Object antes = cboAtencion.getSelectedItem();
            llenando = true;
            cboAtencion.removeAllItems();
            lista.stream().filter(a -> !facturadas.contains(a.getIdAtencion())).forEach(cboAtencion::addItem);
            if (antes instanceof AtencionActiva a) {
                for (int i = 0; i < cboAtencion.getItemCount(); i++) {
                    if (cboAtencion.getItemAt(i).getIdAtencion() == a.getIdAtencion()) {
                        cboAtencion.setSelectedIndex(i);
                    }
                }
            }
            llenando = false;
            mostrarAtencion();                          // una sola vez, con la atención ya elegida
        });
    }

    private AtencionActiva actual() {
        return (AtencionActiva) cboAtencion.getSelectedItem();
    }

    /** Pinta el encabezado, los cargos y el resumen de la atención elegida. */
    private void mostrarAtencion() {
        AtencionActiva a = actual();
        avisoServicios.ocultar();
        avisoCobro.ocultar();
        boolean hay = a != null;
        btnAgregar.setEnabled(hay && a.getHoraFin() == null);
        btnFin.setEnabled(hay && a.getHoraFin() == null);
        if (!hay) {
            lblPaciente.setText("Sin atenciones abiertas");
            for (JLabel l : new JLabel[]{lblConsulta, lblMedico, lblInicio}) {
                l.setText(" ");
            }
            chipCategoria.setTexto("—");
            modelo.setRowCount(0);
            btnPagar.setEnabled(false);
            btnPendiente.setEnabled(false);
            mostrarExitoPendiente();
            return;
        }
        lblPaciente.setText(a.getPaciente());
        lblConsulta.setText(a.getTipoConsulta() + (a.getOrigen().equals("turno") ? " · sin cita" : ""));
        lblMedico.setText(a.getMedico());
        lblInicio.setText("Inició a las " + Formato.hora(a.getHoraInicio())
                + (a.getHoraFin() != null ? " · terminó a las " + Formato.hora(a.getHoraFin()) : ""));
        chipCategoria.setTexto(a.getCategoria().toString());   // CORRECCIÓN ENTREGA 1 (obs. 3): ahora es SubtipoPaciente
        txtFin.setText(a.getHoraFin() != null ? Formato.hora(a.getHoraFin()) : Formato.hora(LocalTime.now()));
        cargarCargosYCosto(a);
    }

    private void cargarCargosYCosto(AtencionActiva a) {
        SegundoPlano.ejecutar(this, () -> new Object[]{
                atenciones.cargos(a.getIdAtencion()), costos.calcular(a.getIdTipoConsulta(), a.getIdPaciente())}, d -> {
            @SuppressWarnings("unchecked") List<Cargo> lista = (List<Cargo>) d[0];
            DetalleCosto costo = (DetalleCosto) d[1];
            cargos = lista;
            modelo.setRowCount(0);
            for (Cargo c : cargos) {
                BigDecimal subtotal = c.getPrecioAplicado().multiply(BigDecimal.valueOf(c.getCantidad()));
                modelo.addRow(new Object[]{c.getServicio(), c.getCantidad(), Formato.pesos(c.getPrecioAplicado()),
                        Formato.pesos(subtotal)});
            }
            BigDecimal servicios = CostoService.totalServicios(cargos);
            lblTotalServicios.setText("Total servicios: " + Formato.pesos(servicios));

            boolean hayDescuento = costo.getPorcentajeDescuento().signum() > 0;
            lblConsultaTexto.setText(a.getTipoConsulta());
            lblConsultaValor.setText(Formato.pesos(costo.getCostoBase()));
            lblDescuentoTexto.setText(hayDescuento
                    ? "Descuento convenio (" + Formato.porcentaje(costo.getPorcentajeDescuento()) + ")" : "Sin descuento");
            lblDescuentoValor.setText(hayDescuento ? "− " + Formato.pesos(costo.getValorDescuento()) : "$ 0");
            lblServiciosValor.setText(Formato.pesos(servicios));
            totalAPagar = CostoService.total(costo.getCostoBase(), costo.getPorcentajeDescuento(), cargos);
            lblTotal.setText(Formato.pesos(totalAPagar));
            btnPagar.setText("Pagar ahora · " + Formato.pesos(totalAPagar));

            boolean cerrada = a.getHoraFin() != null;          // HU-11 caso 4: sin hora de fin no hay factura
            btnPagar.setEnabled(cerrada);
            btnPendiente.setEnabled(cerrada);
            if (!mostrarExitoPendiente() && !cerrada) {
                avisoCobro.info("Registre la hora de fin de la atención para poder cobrar.");
            }
        });
    }

    /** Muestra el último cobro hecho, si hay uno esperando. Devuelve true si mostró algo. */
    private boolean mostrarExitoPendiente() {
        if (exitoPendiente == null) {
            return false;
        }
        avisoCobro.exito(exitoPendiente);
        exitoPendiente = null;
        return true;
    }

    private void agregarCargo() {
        AtencionActiva a = actual();
        ItemCatalogo servicio = (ItemCatalogo) cboServicio.getSelectedItem();
        if (a == null || servicio == null) {
            return;
        }
        int cantidad = (Integer) spnCantidad.getValue();
        BigDecimal precio = new BigDecimal(servicio.getDetalle());   // precio vigente del catálogo (HU-15 caso 3)
        SegundoPlano.ejecutar(this, () -> {
            atenciones.agregarCargo(a.getIdAtencion(), servicio.getId(), servicio.getNombre(), cantidad, precio);
            return null;
        }, x -> {
            cargarCargosYCosto(a);
            avisoServicios.exito(servicio.getNombre() + " cargado a la cuenta de " + a.getPaciente() + ".");
        });
    }

    private void registrarFin() {
        AtencionActiva a = actual();
        LocalTime fin = Validador.hora(txtFin.getText());
        if (a == null) {
            return;
        }
        if (fin == null) {
            avisoServicios.error("Escriba la hora de fin en formato HH:mm, por ejemplo 10:05.");
            return;
        }
        SegundoPlano.ejecutar(this, () -> {
            atenciones.registrarFin(a.getIdAtencion(), a.getHoraInicio(), fin);   // HU-11 caso 5 se valida allí
            return null;
        }, x -> cargarAtenciones());
    }

    /** Genera la factura: pagada ahora o pendiente (deuda, HU-12 caso 1). */
    private void facturar(boolean pagaAhora) {
        AtencionActiva a = actual();
        if (a == null) {
            return;
        }
        String metodo = segMetodo.getTextoSeleccionado().toLowerCase();
        btnPagar.setEnabled(false);
        btnPendiente.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> facturas.generarFactura(a.getIdAtencion(), pagaAhora, metodo), idFactura -> {
            facturadas.add(a.getIdAtencion());
            String texto = pagaAhora
                    ? "Factura pagada en " + metodo + " por " + Formato.pesos(totalAPagar) + "."
                    : "Factura pendiente por " + Formato.pesos(totalAPagar) + ": queda como deuda de " + a.getPaciente() + ".";
            exitoPendiente = texto;               // se muestra cuando termine de recargar
            cargarAtenciones();
        });
    }

    /** Cobro posterior de una factura pendiente (HU-12 caso 2). */
    private void cobrarDeuda() {
        String doc = JOptionPane.showInputDialog(this, "Documento del paciente:", "Cobrar una deuda",
                JOptionPane.QUESTION_MESSAGE);
        if (doc == null || doc.isBlank()) {
            return;
        }
        SegundoPlano.ejecutar(this, () -> {
            Optional<PacienteResumen> p = pacientes.buscarPorDocumento(doc.trim());
            return new Object[]{p.orElse(null), p.isPresent() ? facturas.pendientes(p.get().getIdPersona()) : List.of()};
        }, d -> {
            PacienteResumen p = (PacienteResumen) d[0];
            @SuppressWarnings("unchecked") List<FacturaPendiente> pendientes = (List<FacturaPendiente>) d[1];
            if (p == null) {
                JOptionPane.showMessageDialog(this, "No hay paciente con ese documento.");
                return;
            }
            if (pendientes.isEmpty()) {
                JOptionPane.showMessageDialog(this, p.getNombreCompleto() + " no tiene deudas pendientes.");
                return;
            }
            JComboBox<String> cboFactura = new JComboBox<>();
            pendientes.forEach(f -> cboFactura.addItem(f.getNumFactura() + " · " + Formato.fecha(f.getFecha())
                    + " · " + Formato.pesos(f.getTotal())));
            JComboBox<String> cboMetodo = new JComboBox<>(new String[]{"efectivo", "tarjeta", "transferencia"});
            JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
            form.add(new JLabel("Deudas de " + p.getNombreCompleto() + ":"));
            form.add(cboFactura);
            form.add(new JLabel("Método de pago:"));
            form.add(cboMetodo);
            int r = JOptionPane.showConfirmDialog(this, form, "Registrar pago", JOptionPane.OK_CANCEL_OPTION);
            if (r != JOptionPane.OK_OPTION) {
                return;
            }
            FacturaPendiente f = pendientes.get(cboFactura.getSelectedIndex());
            String metodo = (String) cboMetodo.getSelectedItem();
            SegundoPlano.ejecutar(this, () -> {
                facturas.registrarPago(f.getIdFactura(), metodo);
                return null;
            }, x -> avisoCobro.exito("Pago registrado: la factura " + f.getNumFactura() + " quedó pagada."));
        });
    }
}
