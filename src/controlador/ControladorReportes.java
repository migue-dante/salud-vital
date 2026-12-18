package controlador;

import modelo.Catalogo;
import modelo.ItemCatalogo;
import modelo.TablaReporte;
import modelo.TipoReporte;
import servicio.CatalogoService;
import servicio.ReporteService;
import util.Validador;
import vista.comun.MensajeError;
import vista.direccion.ReportesPanel;

import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Controlador de reportes de dirección (HU-18 a HU-24). */
public class ControladorReportes implements ControladorPantalla, ActionListener, ListSelectionListener {
    private final ReportesPanel vista;
    private final ReporteService modelo;
    private final CatalogoService catalogos;

    public ControladorReportes(ReportesPanel vista, ReporteService modelo, CatalogoService catalogos) {
        this.vista = vista;
        this.modelo = modelo;
        this.catalogos = catalogos;
        this.vista.getLista().addListSelectionListener(this);
        this.vista.getBtnGenerar().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        if (vista.getCboEspecialidad().getItemCount() == 0) {          // las especialidades se cargan una vez
            try {
                List<ItemCatalogo> especialidades = catalogos.listarActivos(Catalogo.ESPECIALIDAD);
                vista.getCboEspecialidad().addItem("Todas");
                for (ItemCatalogo e : especialidades) {
                    vista.getCboEspecialidad().addItem(e);
                }
            } catch (SQLException ex) {
                MensajeError.mostrar(vista, ex);
            }
        }
        if (vista.getLista().getSelectedIndex() < 0) {
            vista.getLista().setSelectedIndex(0);                        // dispara valueChanged
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnGenerar()) {
            generar();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            elegirReporte();
        }
    }

    /** Qué filtros usa cada reporte (según los criterios de aceptación de cada historia). */
    private static List<String> filtrosDe(TipoReporte tipo) {
        switch (tipo) {
            case SERVICIOS_DISPONIBLES:
                return List.of("especialidad"); // HU-18 caso 2
            case CITAS_PACIENTE:
                return List.of("documento", "desde", "hasta"); // HU-19
            case INGRESOS_MENSUALES:
                return List.of("anio", "mes"); // HU-20
            case OCUPACION_MEDICOS:
                return List.of("desde", "hasta", "especialidad"); // HU-21
            case SERVICIOS_MAS_SOLICITADOS:
                return List.of("desde", "hasta", "limite"); // HU-22
            case TASA_CANCELACION:
                return List.of("desde", "hasta", "especialidad"); // HU-23
            case DEUDAS_PENDIENTES:
                return List.of(); // HU-24 no pide filtros
            default:
                return List.of();
        }
    }

    private void elegirReporte() {
        TipoReporte tipo = vista.getLista().getSelectedValue();
        if (tipo == null) {
            return;
        }
        List<String> usa = filtrosDe(tipo);
        vista.prepararReporte(tipo.toString(), usa);
        if (usa.contains("documento")) {
            vista.getAviso().info("Escriba el documento del paciente y pulse Generar reporte.");
        } else {
            generar();          // los demás tienen filtros con valor por defecto: se ven de una vez
        }
    }

    private void generar() {
        TipoReporte tipo = vista.getLista().getSelectedValue();
        if (tipo == null) {
            return;
        }
        Map<String, Object> valores = new HashMap<>();
        List<String> usa = filtrosDe(tipo);
        if (usa.contains("documento")) {
            String documento = vista.getTxtDocumento().getText();
            if (Validador.vacio(documento)) {
                vista.getAviso().error("Escriba el documento del paciente.");
                return;
            }
            valores.put("documento", documento.trim());
        }
        if (usa.contains("desde")) {
            LocalDate desde = vista.getTxtDesde().getFecha();
            LocalDate hasta = vista.getTxtHasta().getFecha();
            if (hasta.isBefore(desde)) {
                vista.getAviso().error("La fecha final no puede ser anterior a la inicial.");
                return;
            }
            valores.put("desde", desde);
            valores.put("hasta", hasta);
        }
        if (usa.contains("especialidad")) {
            Object elegida = vista.getCboEspecialidad().getSelectedItem();
            if (elegida instanceof ItemCatalogo) {                         // "Todas" no filtra
                valores.put("idEspecialidad", ((ItemCatalogo) elegida).getId());
            }
        }
        if (usa.contains("anio")) {
            valores.put("anio", vista.getSpnAnio().getValue());
            valores.put("mes", vista.getCboMes().getSelectedIndex() + 1);
        }
        if (usa.contains("limite")) {
            valores.put("limite", vista.getSpnLimite().getValue());
        }
        vista.getAviso().ocultar();
        TablaReporte resultado;
        try {
            resultado = modelo.ejecutar(tipo, valores);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.mostrarResultado(resultado.getColumnas(), resultado.getFilas());
        if (resultado.getFilas().isEmpty()) {                            // HU-19 caso 3, HU-20 caso 2
            vista.getAviso().info("No hay datos para esos filtros.");
        }
    }
}
