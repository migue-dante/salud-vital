package controlador;

import modelo.Catalogo;
import modelo.ConvenioNuevo;
import modelo.ConvenioResumen;
import modelo.DescuentoConvenio;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import servicio.ConvenioService;
import util.Formato;
import util.Validador;
import vista.admin.ConveniosPanel;
import vista.comun.MensajeError;
import vista.comun.TablaHelper;

import javax.swing.JCheckBox;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Controlador de convenios (HU-14). */
public class ControladorConvenios implements ControladorPantalla, ActionListener, ListSelectionListener {
    private final ConveniosPanel vista;
    private final ConvenioService modelo;
    private final CatalogoService catalogos;
    private List<ConvenioResumen> lista = new ArrayList<>();
    private List<ItemCatalogo> tipos = new ArrayList<>();      // misma posición que las casillas de descuento
    private int idActual = 0;                                  // 0 = convenio nuevo

    public ControladorConvenios(ConveniosPanel vista, ConvenioService modelo, CatalogoService catalogos) {
        this.vista = vista;
        this.modelo = modelo;
        this.catalogos = catalogos;
        this.vista.getTabla().getSelectionModel().addListSelectionListener(this);
        this.vista.getBtnNuevo().addActionListener(this);
        this.vista.getBtnGuardar().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnNuevo()) {
            idActual = 0;
            vista.limpiarFormulario();
        } else if (e.getSource() == vista.getBtnGuardar()) {
            guardar();
        } else {
            int i = vista.getChecksDescuento().indexOf(e.getSource());   // ¿marcó o desmarcó un tipo?
            if (i >= 0) {
                JCheckBox check = vista.getChecksDescuento().get(i);
                vista.getTxtPorcentajes().get(i).setEnabled(check.isSelected());
            }
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            abrirElegido();
        }
    }

    private void cargar() {
        List<ItemCatalogo> empresas;
        try {
            lista = modelo.listar();
            empresas = catalogos.listarActivos(Catalogo.EMPRESA);
            tipos = catalogos.listarActivos(Catalogo.TIPO_CONSULTA);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        LocalDate hoy = LocalDate.now();
        vista.getModelo().setRowCount(0);
        for (ConvenioResumen c : lista) {
            vista.getModelo().addRow(new Object[]{c.getNombre(), c.getEmpresa(), Formato.fecha(c.getFechaFin()),
                    c.estado(hoy)});
        }
        vista.getCboEmpresa().removeAllItems();
        for (ItemCatalogo empresa : empresas) {
            vista.getCboEmpresa().addItem(empresa);
        }
        List<String> nombres = new ArrayList<>();
        for (ItemCatalogo t : tipos) {
            nombres.add(t.getNombre());
        }
        vista.armarDescuentos(nombres);
        for (JCheckBox check : vista.getChecksDescuento()) {
            check.addActionListener(this);
        }
    }

    private void abrirElegido() {
        int fila = TablaHelper.filaModelo(vista.getTabla());
        if (fila < 0) {
            return;
        }
        ConvenioResumen c = lista.get(fila);
        List<DescuentoConvenio> descuentos;
        try {
            descuentos = modelo.descuentos(c.getIdConvenio());
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        idActual = c.getIdConvenio();
        vista.getLblTitulo().setText(c.getNombre());
        for (int i = 0; i < vista.getCboEmpresa().getItemCount(); i++) {
            if (vista.getCboEmpresa().getItemAt(i).getId() == c.getIdEmpresa()) {
                vista.getCboEmpresa().setSelectedIndex(i);
            }
        }
        vista.getTxtNombre().setText(c.getNombre());
        vista.getTxtInicio().setFecha(c.getFechaInicio());
        vista.getTxtFin().setFecha(c.getFechaFin());
        vista.getTxtBeneficios().setText(c.getBeneficios());
        for (int i = 0; i < tipos.size(); i++) {
            DescuentoConvenio d = buscarDescuento(descuentos, tipos.get(i).getId());
            if (d == null) {
                vista.mostrarDescuento(i, false, "");
            } else {
                vista.mostrarDescuento(i, true, d.getPorcentaje().stripTrailingZeros().toPlainString());
            }
        }
        vista.getAviso().ocultar();
    }

    private DescuentoConvenio buscarDescuento(List<DescuentoConvenio> descuentos, int idTipoConsulta) {
        for (DescuentoConvenio d : descuentos) {
            if (d.getIdTipoConsulta() == idTipoConsulta) {
                return d;
            }
        }
        return null;
    }

    private void guardar() {
        ItemCatalogo empresa = (ItemCatalogo) vista.getCboEmpresa().getSelectedItem();
        String nombre = vista.getTxtNombre().getText();
        if (empresa == null || Validador.vacio(nombre)) {
            vista.getAviso().error("Elija la empresa y escriba el nombre del convenio.");
            return;
        }
        List<DescuentoConvenio> descuentos = new ArrayList<>();
        for (int i = 0; i < tipos.size(); i++) {
            if (!vista.getChecksDescuento().get(i).isSelected()) {
                continue;
            }
            ItemCatalogo tipo = tipos.get(i);
            BigDecimal p = Validador.porcentaje(vista.getTxtPorcentajes().get(i).getText());
            if (p == null) {                                                         // HU-14 caso 2
                vista.getAviso().error("El descuento de " + tipo.getNombre() + " debe estar entre 0 % y 100 %.");
                return;
            }
            descuentos.add(new DescuentoConvenio(tipo.getId(), tipo.getNombre(), p));
        }
        ConvenioNuevo convenio = new ConvenioNuevo(idActual, empresa.getId(), nombre.trim(),
                vista.getTxtBeneficios().getText().trim(), vista.getTxtInicio().getFecha(), vista.getTxtFin().getFecha());
        try {
            modelo.guardar(convenio, descuentos);
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        cargar();                                      // vuelve a armar las casillas: el formulario queda para uno nuevo
        idActual = 0;
        vista.limpiarFormulario();
        vista.getAviso().exito("Convenio guardado con " + descuentos.size() + " descuentos. Se aplica a sus pacientes "
                + "mientras esté vigente.");
    }
}
