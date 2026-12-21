package controlador;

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
import vista.comun.MensajeError;
import vista.recepcion.AtencionPanel;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Controlador de atención y caja (HU-10 a HU-12 y HU-25): servicios, fin de la atención, cobro y deudas. */
public class ControladorAtencion implements ControladorPantalla, ActionListener {
    private final AtencionPanel vista;
    private final AtencionService modelo;
    private final CatalogoService catalogos;
    private final CostoService costos;
    private final FacturaService facturas;
    private final PacienteService pacientes;

    private final Set<Integer> facturadas = new HashSet<>();   // atenciones ya cobradas en esta sesión
    private List<Cargo> cargos = new ArrayList<>();
    private BigDecimal totalAPagar = BigDecimal.ZERO;
    private String exitoPendiente;          // mensaje de cobro que se muestra después de recargar la lista
    private boolean llenando;               // mientras se llena el combo no se reacciona a sus eventos

    public ControladorAtencion(AtencionPanel vista, AtencionService modelo, CatalogoService catalogos,
                               CostoService costos, FacturaService facturas, PacienteService pacientes) {
        this.vista = vista;
        this.modelo = modelo;
        this.catalogos = catalogos;
        this.costos = costos;
        this.facturas = facturas;
        this.pacientes = pacientes;
        this.vista.getCboAtencion().addActionListener(this);
        this.vista.getBtnAgregar().addActionListener(this);
        this.vista.getBtnFin().addActionListener(this);
        this.vista.getBtnPagar().addActionListener(this);
        this.vista.getBtnPendiente().addActionListener(this);
        this.vista.getBtnDeuda().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        if (vista.getCboServicio().getItemCount() == 0) {          // el catálogo se carga una sola vez
            try {
                for (ItemCatalogo s : catalogos.listarActivos(Catalogo.SERVICIO_ADICIONAL)) {
                    vista.getCboServicio().addItem(s);
                }
            } catch (SQLException ex) {
                MensajeError.mostrar(vista, ex);
            }
        }
        cargarAtenciones();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object fuente = e.getSource();
        if (fuente == vista.getCboAtencion()) {
            if (!llenando) {
                mostrarAtencion();
            }
        } else if (fuente == vista.getBtnAgregar()) {
            agregarCargo();
        } else if (fuente == vista.getBtnFin()) {
            registrarFin();
        } else if (fuente == vista.getBtnPagar()) {
            facturar(true);
        } else if (fuente == vista.getBtnPendiente()) {
            facturar(false);
        } else if (fuente == vista.getBtnDeuda()) {
            cobrarDeuda();
        }
    }

    private void cargarAtenciones() {
        List<AtencionActiva> lista;
        try {
            lista = modelo.enCurso();
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        AtencionActiva antes = actual();
        llenando = true;
        vista.getCboAtencion().removeAllItems();
        for (AtencionActiva a : lista) {
            if (!facturadas.contains(a.getIdAtencion())) {
                vista.getCboAtencion().addItem(a);
                if (antes != null && a.getIdAtencion() == antes.getIdAtencion()) {   // deja elegida la misma
                    vista.getCboAtencion().setSelectedItem(a);
                }
            }
        }
        llenando = false;
        mostrarAtencion();                          // una sola vez, con la atención ya elegida
    }

    private AtencionActiva actual() {
        return (AtencionActiva) vista.getCboAtencion().getSelectedItem();
    }

    /** Pinta el encabezado, los cargos y el resumen de la atención elegida. */
    private void mostrarAtencion() {
        AtencionActiva a = actual();
        vista.getAvisoServicios().ocultar();
        vista.getAvisoCobro().ocultar();
        if (a == null) {
            vista.sinAtencion();
            vista.habilitarCargos(false);
            vista.habilitarCobro(false);
            mostrarExitoPendiente();
            return;
        }
        vista.habilitarCargos(a.getHoraFin() == null);
        String consulta = a.getTipoConsulta();
        if (a.getOrigen().equals("turno")) {
            consulta = consulta + " · sin cita";
        }
        String inicio = "Inició a las " + Formato.hora(a.getHoraInicio());
        String horaFin = Formato.hora(LocalTime.now());              // propuesta: la hora actual
        if (a.getHoraFin() != null) {
            inicio = inicio + " · terminó a las " + Formato.hora(a.getHoraFin());
            horaFin = Formato.hora(a.getHoraFin());
        }
        // CORRECCIÓN ENTREGA 1 (obs. 3): la categoría ahora es SubtipoPaciente
        vista.mostrarAtencion(a.getPaciente(), consulta, a.getMedico(), inicio, a.getCategoria().toString(), horaFin);
        cargarCargosYCosto(a);
    }

    private void cargarCargosYCosto(AtencionActiva a) {
        DetalleCosto costo;
        try {
            cargos = modelo.cargos(a.getIdAtencion());
            costo = costos.calcular(a.getIdTipoConsulta(), a.getIdPaciente());
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getModelo().setRowCount(0);
        for (Cargo c : cargos) {
            BigDecimal subtotal = c.getPrecioAplicado().multiply(BigDecimal.valueOf(c.getCantidad()));
            vista.getModelo().addRow(new Object[]{c.getServicio(), c.getCantidad(), Formato.pesos(c.getPrecioAplicado()),
                    Formato.pesos(subtotal)});
        }
        BigDecimal servicios = CostoService.totalServicios(cargos);
        vista.setTotalServicios("Total servicios: " + Formato.pesos(servicios));

        String textoDescuento = "Sin descuento";
        String valorDescuento = "$ 0";
        if (costo.getPorcentajeDescuento().signum() > 0) {
            textoDescuento = "Descuento convenio (" + Formato.porcentaje(costo.getPorcentajeDescuento()) + ")";
            valorDescuento = "− " + Formato.pesos(costo.getValorDescuento());
        }
        totalAPagar = CostoService.total(costo.getCostoBase(), costo.getPorcentajeDescuento(), cargos);
        vista.mostrarCobro(a.getTipoConsulta(), Formato.pesos(costo.getCostoBase()), textoDescuento, valorDescuento,
                Formato.pesos(servicios), Formato.pesos(totalAPagar));

        boolean cerrada = a.getHoraFin() != null;          // HU-11 caso 4: sin hora de fin no hay factura
        vista.habilitarCobro(cerrada);
        if (!mostrarExitoPendiente() && !cerrada) {
            vista.getAvisoCobro().info("Registre la hora de fin de la atención para poder cobrar.");
        }
    }

    /** Muestra el último cobro hecho, si hay uno esperando. Devuelve true si mostró algo. */
    private boolean mostrarExitoPendiente() {
        if (exitoPendiente == null) {
            return false;
        }
        vista.getAvisoCobro().exito(exitoPendiente);
        exitoPendiente = null;
        return true;
    }

    private void agregarCargo() {
        AtencionActiva a = actual();
        ItemCatalogo servicio = (ItemCatalogo) vista.getCboServicio().getSelectedItem();
        if (a == null || servicio == null) {
            return;
        }
        int cantidad = (Integer) vista.getSpnCantidad().getValue();
        BigDecimal precio = new BigDecimal(servicio.getDetalle());   // precio vigente del catálogo (HU-15 caso 3)
        try {
            modelo.agregarCargo(a.getIdAtencion(), servicio.getId(), servicio.getNombre(), cantidad, precio);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cargarCargosYCosto(a);
        vista.getAvisoServicios().exito("Se cargó " + servicio.getNombre() + " a la cuenta de " + a.getPaciente() + ".");
    }

    private void registrarFin() {
        AtencionActiva a = actual();
        if (a == null) {
            return;
        }
        LocalTime fin = Validador.hora(vista.getTxtFin().getText());
        if (fin == null) {
            vista.getAvisoServicios().error("Escriba la hora de fin en formato HH:mm, por ejemplo 10:05.");
            return;
        }
        try {
            modelo.registrarFin(a.getIdAtencion(), a.getHoraInicio(), fin);   // HU-25 caso 2 se valida allí
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cargarAtenciones();
    }

    /** Genera la factura: pagada ahora o pendiente (deuda, HU-12 caso 1). */
    private void facturar(boolean pagaAhora) {
        AtencionActiva a = actual();
        if (a == null) {
            return;
        }
        String metodo = vista.getSegMetodo().getTextoSeleccionado().toLowerCase();
        try {
            facturas.generarFactura(a.getIdAtencion(), pagaAhora, metodo);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        facturadas.add(a.getIdAtencion());
        if (pagaAhora) {
            exitoPendiente = "Factura pagada: " + Formato.pesos(totalAPagar) + " (" + metodo + ").";
        } else {
            exitoPendiente = "Factura pendiente por " + Formato.pesos(totalAPagar) + ": queda como deuda de "
                    + a.getPaciente() + ".";
        }
        cargarAtenciones();                       // el mensaje se muestra cuando termine de recargar
    }

    /** Cobro posterior de una factura pendiente (HU-12 caso 2). */
    private void cobrarDeuda() {
        String doc = vista.pedirDocumento();
        if (doc == null || doc.isBlank()) {
            return;
        }
        PacienteResumen p;
        List<FacturaPendiente> pendientes = new ArrayList<>();
        try {
            p = pacientes.buscarPorDocumento(doc.trim());
            if (p != null) {
                pendientes = facturas.pendientes(p.getIdPersona());
            }
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (p == null) {
            vista.mostrarMensaje("No hay paciente con ese documento.");
            return;
        }
        if (pendientes.isEmpty()) {
            vista.mostrarMensaje(p.getNombreCompleto() + " no tiene deudas pendientes.");
            return;
        }
        List<String> textos = new ArrayList<>();
        for (FacturaPendiente f : pendientes) {
            textos.add(f.getNumFactura() + " · " + Formato.fecha(f.getFecha()) + " · " + Formato.pesos(f.getTotal()));
        }
        if (!vista.confirmarPagoDeuda(p.getNombreCompleto(), textos)) {
            return;
        }
        FacturaPendiente f = pendientes.get(vista.getCboFacturaDeuda().getSelectedIndex());
        String metodo = (String) vista.getCboMetodoDeuda().getSelectedItem();
        try {
            facturas.registrarPago(f.getIdFactura(), metodo);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getAvisoCobro().exito("Pago registrado: la factura " + f.getNumFactura() + " quedó pagada.");
    }
}
