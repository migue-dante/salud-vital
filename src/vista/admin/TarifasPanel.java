package vista.admin;

import modelo.Catalogo;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import util.Formato;
import util.Validador;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.FilaTarjeta;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;
import vista.comun.TablaHelper;

import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Tarifas de consulta (HU-13): elegir un tipo de consulta y cambiar su costo. */
public class TarifasPanel extends Pantalla {
    private final CatalogoService servicio = new CatalogoService();

    // Como el mockup: lista de tarjetas (nombre a la izquierda, costo vigente a la derecha), no una tabla
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Tipo de consulta");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private List<ItemCatalogo> tipos = new ArrayList<>();

    private final JLabel lblNombre = Estilos.etiqueta("Elija un tipo de consulta", Font.BOLD, 19f, Estilos.AZUL);
    private final JLabel lblVigente = Estilos.etiqueta("—", Font.BOLD, 15f, Estilos.TEXTO);
    private final JTextField txtNuevo = new JTextField();
    private final Boton btnGuardar = Boton.primario("Guardar costo");
    private final Aviso aviso = new Aviso();
    private ItemCatalogo actual;

    public TarifasPanel() {
        super("Tarifas de consulta", "Cambie el costo de cada tipo de consulta (HU-13).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarEditor(), 0.58));
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    private JComponent armarLista() {
        TablaHelper.comoTarjetas(tabla);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                elegir();
            }
        });
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(Estilos.subtitulo("Tipos de consulta"), BorderLayout.NORTH);
        p.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        p.add(Estilos.ayuda("El precio de los servicios adicionales (laboratorio, rayos X, vacunas) se cambia en Catálogos."),
                BorderLayout.SOUTH);
        return p;
    }

    private JComponent armarEditor() {
        Boton btnDescartar = Boton.secundario("Descartar");
        btnDescartar.addActionListener(e -> elegir());
        btnGuardar.addActionListener(e -> guardar());
        btnGuardar.setEnabled(false);
        txtNuevo.addActionListener(e -> guardar());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnDescartar);
        botones.add(btnGuardar);

        JPanel tarjeta = Estilos.tarjetaVertical();
        tarjeta.add(Estilos.etiqueta("EDITAR TARIFA", Font.BOLD, 11f, Estilos.TURQUESA_TEXTO));
        tarjeta.add(lblNombre);
        tarjeta.add(Box.createVerticalStrut(16));
        tarjeta.add(Estilos.rejilla(2,
                Estilos.campo("Costo vigente", lblVigente),
                Estilos.campo("Nuevo costo", txtNuevo)));
        tarjeta.add(Estilos.ayuda("Número mayor o igual a 0, en pesos. Vacío o negativo no se guarda."));
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(aviso);
        tarjeta.add(Box.createVerticalStrut(12));
        tarjeta.add(botones);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(tarjeta, BorderLayout.NORTH);
        return derecha;
    }

    private void cargar() {
        SegundoPlano.ejecutar(this, () -> servicio.listarActivos(Catalogo.TIPO_CONSULTA), lista -> {
            int elegido = actual == null ? -1 : actual.id();
            tipos = new ArrayList<>(lista);
            modelo.setRowCount(0);
            for (int i = 0; i < tipos.size(); i++) {
                ItemCatalogo t = tipos.get(i);
                modelo.addRow(new Object[]{new FilaTarjeta(t.nombre(), null, Formato.pesos(new BigDecimal(t.detalle())), null)});
                if (t.id() == elegido) {                               // refresca el costo vigente mostrado
                    actual = t;
                    lblVigente.setText(Formato.pesos(new BigDecimal(t.detalle())));
                }
            }
        });
    }

    private void elegir() {
        int fila = TablaHelper.filaModelo(tabla);
        if (fila < 0) {
            return;
        }
        actual = tipos.get(fila);
        lblNombre.setText(actual.nombre());
        lblVigente.setText(Formato.pesos(new BigDecimal(actual.detalle())));
        txtNuevo.setText(actual.detalle());
        btnGuardar.setEnabled(true);
        aviso.ocultar();
    }

    private void guardar() {
        if (actual == null) {
            return;
        }
        BigDecimal nuevo = Validador.dineroNoNegativo(txtNuevo.getText());
        if (nuevo == null) {                                          // HU-13 caso 2
            aviso.error("El costo no puede quedar vacío ni ser negativo.");
            return;
        }
        int id = actual.id();
        SegundoPlano.ejecutar(this, () -> {
            servicio.actualizarCosto(id, nuevo);
            return null;
        }, x -> {
            aviso.exito("Costo actualizado a " + Formato.pesos(nuevo) + ". Se usa desde ahora; las facturas ya "
                    + "generadas conservan el valor con el que se hicieron.");     // HU-13 casos 1 y 3
            cargar();
        });
    }
}
