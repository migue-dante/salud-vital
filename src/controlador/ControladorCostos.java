package controlador;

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
import vista.comun.MensajeError;
import vista.recepcion.CostosPanel;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Controlador de costos y descuentos (HU-03) y del cálculo del costo total (HU-04). */
public class ControladorCostos implements ControladorPantalla, ActionListener {
    private final CostosPanel vista;
    private final CostoService costos;
    private final CatalogoService catalogos;
    private final ConvenioService convenios;
    private final PacienteService pacientes;
    private final ControladorPrincipal principal;      // para el botón "Ir a Pacientes"
    private PacienteResumen paciente;
    private boolean llenandoTipos;                      // mientras se llena el combo, sus eventos no calculan

    public ControladorCostos(CostosPanel vista, CostoService costos, CatalogoService catalogos,
                             ConvenioService convenios, PacienteService pacientes, ControladorPrincipal principal) {
        this.vista = vista;
        this.costos = costos;
        this.catalogos = catalogos;
        this.convenios = convenios;
        this.pacientes = pacientes;
        this.principal = principal;
        this.vista.getBtnBuscar().addActionListener(this);
        this.vista.getTxtDocumento().addActionListener(this);     // Enter en el documento también busca
        this.vista.getCboTipo().addActionListener(this);
        this.vista.getBtnIrAPacientes().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnBuscar() || e.getSource() == vista.getTxtDocumento()) {
            buscarPaciente();
        } else if (e.getSource() == vista.getCboTipo()) {
            if (!llenandoTipos) {
                calcular();
            }
        } else if (e.getSource() == vista.getBtnIrAPacientes()) {
            principal.mostrar(ControladorPrincipal.PACIENTES);
        }
    }

    /** Llena las dos tablas: tipos de consulta con su costo y convenios con su descuento y estado. */
    private void cargar() {
        List<ItemCatalogo> tipos;
        List<Object[]> filasConvenios = new ArrayList<>();
        try {
            tipos = catalogos.listarActivos(Catalogo.TIPO_CONSULTA);
            LocalDate hoy = LocalDate.now();
            for (ConvenioResumen c : convenios.listar()) {
                List<DescuentoConvenio> ds = convenios.descuentos(c.getIdConvenio());
                filasConvenios.add(new Object[]{c.getNombre(), porcentajes(ds), aplicaA(ds, tipos.size()),
                        Formato.fecha(c.getFechaFin()), c.estado(hoy)});
            }
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        ItemCatalogo anterior = (ItemCatalogo) vista.getCboTipo().getSelectedItem();
        llenandoTipos = true;
        vista.getModeloTipos().setRowCount(0);
        vista.getCboTipo().removeAllItems();
        for (ItemCatalogo t : tipos) {
            vista.getModeloTipos().addRow(new Object[]{t.getNombre(), Formato.pesos(new BigDecimal(t.getDetalle()))});
            vista.getCboTipo().addItem(t);
            if (anterior != null && t.getId() == anterior.getId()) {     // deja elegido el mismo tipo de antes
                vista.getCboTipo().setSelectedItem(t);
            }
        }
        llenandoTipos = false;
        vista.getModeloConvenios().setRowCount(0);
        for (Object[] fila : filasConvenios) {
            vista.getModeloConvenios().addRow(fila);
        }
    }

    /** "15 %" o "10 %, 20 %": los porcentajes distintos del convenio. */
    private static String porcentajes(List<DescuentoConvenio> descuentos) {
        List<String> distintos = new ArrayList<>();
        for (DescuentoConvenio d : descuentos) {
            String p = Formato.porcentaje(d.getPorcentaje());
            if (!distintos.contains(p)) {
                distintos.add(p);
            }
        }
        return String.join(", ", distintos);
    }

    /** "Todas" si el convenio cubre todos los tipos; si no, los nombres separados por coma. */
    private static String aplicaA(List<DescuentoConvenio> descuentos, int totalTipos) {
        if (descuentos.size() == totalTipos) {
            return "Todas";
        }
        List<String> nombres = new ArrayList<>();
        for (DescuentoConvenio d : descuentos) {
            nombres.add(d.getTipoConsulta());
        }
        return String.join(", ", nombres);
    }

    private void buscarPaciente() {
        String doc = vista.getTxtDocumento().getText().trim();
        if (doc.isEmpty()) {
            vista.getAviso().alerta("Escriba el documento del paciente.");
            return;
        }
        try {
            paciente = pacientes.buscarPorDocumento(doc);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (paciente == null) {                                           // HU-04 caso 3
            vista.ocultarPaciente(true);
            vista.getAviso().alerta("No hay ningún paciente con el documento " + doc
                    + ". Regístrelo primero para poder calcular el costo.");
            return;
        }
        vista.getAviso().ocultar();
        vista.mostrarPaciente(paciente.getNombreCompleto(), paciente.getCategoria().toString());
        calcular();
    }

    /** Pide el costo al servicio y muestra base, descuento y total (HU-04 casos 1 y 2). */
    private void calcular() {
        ItemCatalogo tipo = (ItemCatalogo) vista.getCboTipo().getSelectedItem();
        if (paciente == null || tipo == null) {
            return;
        }
        DetalleCosto d;
        try {
            d = costos.calcular(tipo.getId(), paciente.getIdPersona());
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        boolean hayDescuento = d.getPorcentajeDescuento().signum() > 0;
        String textoDescuento;
        String descuento;
        if (hayDescuento) {
            textoDescuento = "Descuento convenio (" + Formato.porcentaje(d.getPorcentajeDescuento()) + ")";
            descuento = "− " + Formato.pesos(d.getValorDescuento());
        } else {
            textoDescuento = "Sin descuento · paciente " + paciente.getCategoria();
            descuento = "$ 0";
        }
        vista.mostrarCosto(Formato.pesos(d.getCostoBase()), textoDescuento, descuento, hayDescuento,
                Formato.pesos(d.getTotal()));
    }
}
