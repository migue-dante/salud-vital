package controlador;

import modelo.Catalogo;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import util.Formato;
import util.Validador;
import vista.admin.TarifasPanel;
import vista.comun.MensajeError;
import vista.comun.TablaHelper;

import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Controlador de tarifas de consulta (HU-13). */
public class ControladorTarifas implements ControladorPantalla, ActionListener, ListSelectionListener {
    private final TarifasPanel vista;
    private final CatalogoService modelo;
    private List<ItemCatalogo> tipos = new ArrayList<>();
    private ItemCatalogo actual;

    public ControladorTarifas(TarifasPanel vista, CatalogoService modelo) {
        this.vista = vista;
        this.modelo = modelo;
        this.vista.getTabla().getSelectionModel().addListSelectionListener(this);
        this.vista.getBtnGuardar().addActionListener(this);
        this.vista.getBtnDescartar().addActionListener(this);
        this.vista.getTxtNuevo().addActionListener(this);      // Enter en el campo también guarda
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnGuardar() || e.getSource() == vista.getTxtNuevo()) {
            guardar();
        } else if (e.getSource() == vista.getBtnDescartar()) {
            elegir();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            elegir();
        }
    }

    private void cargar() {
        try {
            tipos = modelo.listarActivos(Catalogo.TIPO_CONSULTA);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        int elegido = actual == null ? -1 : actual.getId();
        vista.getModelo().setRowCount(0);
        for (ItemCatalogo t : tipos) {
            vista.getModelo().addRow(new Object[]{t.getNombre(), Formato.pesos(new BigDecimal(t.getDetalle()))});
            if (t.getId() == elegido) {                                   // refresca el costo vigente mostrado
                actual = t;
                vista.setCostoVigente(Formato.pesos(new BigDecimal(t.getDetalle())));
            }
        }
    }

    private void elegir() {
        int fila = TablaHelper.filaModelo(vista.getTabla());
        if (fila < 0) {
            return;
        }
        actual = tipos.get(fila);
        vista.mostrarTipo(actual.getNombre(), Formato.pesos(new BigDecimal(actual.getDetalle())), actual.getDetalle());
        vista.getBtnGuardar().setEnabled(true);
        vista.getAviso().ocultar();
    }

    private void guardar() {
        if (actual == null) {
            return;
        }
        BigDecimal nuevo = Validador.dineroNoNegativo(vista.getTxtNuevo().getText());
        if (nuevo == null) {                                              // HU-13 caso 2
            vista.getAviso().error("El costo no puede quedar vacío ni ser negativo.");
            return;
        }
        try {
            modelo.actualizarCosto(actual.getId(), nuevo);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getAviso().exito("Costo actualizado a " + Formato.pesos(nuevo) + ". Se usa desde ahora; las facturas ya "
                + "generadas conservan el valor con el que se hicieron.");          // HU-13 casos 1 y 3
        cargar();
    }
}
