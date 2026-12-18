package controlador;

import modelo.Catalogo;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import util.Formato;
import util.Validador;
import vista.admin.PestanaCatalogo;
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

/** Controlador de una pestaña de catálogos: lista, crea, edita y activa o desactiva registros. */
public class ControladorPestanaCatalogo implements ActionListener, ListSelectionListener {
    private final PestanaCatalogo vista;
    private final CatalogoService modelo;
    private final Catalogo tipo;
    private List<ItemCatalogo> items = new ArrayList<>();
    private ItemCatalogo actual;                     // null = registro nuevo

    public ControladorPestanaCatalogo(PestanaCatalogo vista, CatalogoService modelo) {
        this.vista = vista;
        this.modelo = modelo;
        this.tipo = vista.getTipo();
        this.vista.getTabla().getSelectionModel().addListSelectionListener(this);
        this.vista.getBtnNuevo().addActionListener(this);
        this.vista.getBtnGuardar().addActionListener(this);
        this.vista.getBtnActivo().addActionListener(this);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnNuevo()) {
            actual = null;
            vista.limpiarFormulario();
        } else if (e.getSource() == vista.getBtnGuardar()) {
            guardar();
        } else if (e.getSource() == vista.getBtnActivo()) {
            cambiarActivo();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            abrirElegido();
        }
    }

    public void cargar() {
        try {
            items = modelo.listar(tipo);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getModelo().setRowCount(0);
        for (ItemCatalogo i : items) {
            String detalle = tipo.detalleEsDinero() ? Formato.pesos(new BigDecimal(i.getDetalle())) : i.getDetalle();
            vista.getModelo().addRow(new Object[]{i.getNombre(), detalle, i.isActivo() ? "activo" : "inactivo"});
        }
    }

    private void abrirElegido() {
        int fila = TablaHelper.filaModelo(vista.getTabla());
        if (fila < 0) {
            return;
        }
        actual = items.get(fila);
        vista.mostrarRegistro(actual.getNombre(), actual.getDetalle(), actual.isActivo());
    }

    private void guardar() {
        String nombre = vista.getTxtNombre().getText().trim();
        String detalle = vista.getTxtDetalle().getText().trim();
        if (nombre.isEmpty()) {
            vista.getAviso().error("El nombre es obligatorio.");
            return;
        }
        if (tipo.detalleEsDinero()) {
            BigDecimal valor = Validador.dineroNoNegativo(detalle);
            if (valor == null) {
                vista.getAviso().error("El " + tipo.getDetalle().toLowerCase() + " debe ser un número mayor o igual a 0.");
                return;
            }
            detalle = valor.toPlainString();
        }
        ItemCatalogo item = new ItemCatalogo(actual == null ? 0 : actual.getId(), nombre, detalle,
                actual == null || actual.isActivo());
        try {
            modelo.guardar(tipo, item);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getAviso().exito("Guardado: " + nombre + ". Ya aparece en las listas de selección.");
        cargar();
    }

    private void cambiarActivo() {
        if (actual == null) {
            return;
        }
        boolean nuevo = !actual.isActivo();
        try {
            modelo.cambiarActivo(tipo, actual.getId(), nuevo);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getAviso().info(actual.getNombre() + (nuevo ? " quedó activo." : " quedó inactivo y ya no sale en las listas."));
        actual = new ItemCatalogo(actual.getId(), actual.getNombre(), actual.getDetalle(), nuevo);
        vista.getBtnActivo().setText(nuevo ? "Desactivar" : "Activar");
        cargar();
    }
}
