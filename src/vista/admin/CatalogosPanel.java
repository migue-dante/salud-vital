package vista.admin;

import modelo.Catalogo;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import util.Formato;
import util.Validador;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.Segmentado;
import vista.comun.SegundoPlano;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Catálogos (HU-15): una pestaña por catálogo, cada una con su lista y su formulario. */
public class CatalogosPanel extends Pantalla {
    private final CatalogoService servicio = new CatalogoService();
    private final List<Pestana> pestanas = new ArrayList<>();

    public CatalogosPanel() {
        super("Catálogos", "Especialidades, aseguradoras, empresas, tipos de consulta y servicios con su precio (HU-15).");
        // Pestañas como en el mockup: una barra de opciones arriba y un CardLayout con un panel por catálogo
        Catalogo[] catalogos = Catalogo.values();
        String[] titulos = new String[catalogos.length];
        CardLayout tarjetas = new CardLayout();
        JPanel contenido = new JPanel(tarjetas);
        contenido.setOpaque(false);
        for (int i = 0; i < catalogos.length; i++) {
            Pestana p = new Pestana(catalogos[i]);
            pestanas.add(p);
            titulos[i] = catalogos[i].getTitulo();
            contenido.add(p, titulos[i]);
        }
        Segmentado barra = new Segmentado(titulos);
        barra.alCambiar(i -> {
            tarjetas.show(contenido, titulos[i]);
            pestanas.get(i).cargar();
        });
        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));    // la barra no ocupa todo el ancho
        arriba.setOpaque(false);
        arriba.add(barra);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 16));
        cuerpo.setOpaque(false);
        cuerpo.add(arriba, BorderLayout.NORTH);
        cuerpo.add(contenido, BorderLayout.CENTER);
        setCuerpo(cuerpo);
    }

    @Override
    public void alMostrar() {
        pestanas.forEach(Pestana::cargar);
    }

    /** Lo que hay dentro de cada pestaña: tabla a la izquierda y formulario a la derecha. */
    private final class Pestana extends JPanel {
        private final Catalogo tipo;
        private final DefaultTableModel modelo;
        private final JTable tabla;
        private final JTextField txtNombre = new JTextField();
        private final JTextField txtDetalle = new JTextField();
        private final JLabel lblTitulo = Estilos.subtitulo("Nuevo registro");
        private final Boton btnActivo = Boton.peligro("Desactivar");
        private final Aviso aviso = new Aviso();
        private List<ItemCatalogo> items = new ArrayList<>();
        private ItemCatalogo actual;              // null = registro nuevo

        Pestana(Catalogo tipo) {
            super(new BorderLayout());
            this.tipo = tipo;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 0, 0, 0));
            modelo = TablaHelper.modeloSoloLectura("Nombre", tipo.getDetalle(), "Estado");
            tabla = TablaHelper.tabla(modelo);
            TablaHelper.columnaChip(tabla, 2);
            TablaHelper.anchos(tabla, 42, 40, 18);
            if (tipo.detalleEsDinero()) {
                TablaHelper.columnaDerecha(tabla, 1);
            }
            tabla.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting()) {
                    abrirElegido();
                }
            });
            add(Estilos.dosColumnas(TablaHelper.conScroll(tabla), armarFormulario(), 0.6), BorderLayout.CENTER);
        }

        private JComponent armarFormulario() {
            Boton btnNuevo = Boton.secundario("Nuevo");
            Boton btnGuardar = Boton.primario("Guardar");
            btnNuevo.addActionListener(e -> limpiar());
            btnGuardar.addActionListener(e -> guardar());
            btnActivo.addActionListener(e -> cambiarActivo());
            btnActivo.setVisible(false);

            JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            botones.setOpaque(false);
            botones.setAlignmentX(Component.LEFT_ALIGNMENT);
            botones.add(btnActivo);
            botones.add(btnNuevo);
            botones.add(btnGuardar);

            JPanel form = Estilos.tarjetaVertical();
            form.add(lblTitulo);
            form.add(Box.createVerticalStrut(14));
            form.add(Estilos.campo("Nombre (único)", txtNombre));
            form.add(Box.createVerticalStrut(10));
            form.add(Estilos.campo(tipo.getDetalle() + (tipo.detalleEsDinero() ? " en pesos" : ""), txtDetalle));
            form.add(Box.createVerticalStrut(12));
            form.add(aviso);
            form.add(Box.createVerticalStrut(12));
            form.add(botones);
            form.add(Estilos.ayuda("Un registro que ya se usa no se borra: se desactiva y deja de salir en las listas."));

            JPanel derecha = new JPanel(new BorderLayout());
            derecha.setOpaque(false);
            derecha.add(form, BorderLayout.NORTH);
            return derecha;
        }

        void cargar() {
            SegundoPlano.ejecutar(this, () -> servicio.listar(tipo), lista -> {
                items = new ArrayList<>(lista);
                modelo.setRowCount(0);
                for (ItemCatalogo i : items) {
                    String detalle = tipo.detalleEsDinero() ? Formato.pesos(new BigDecimal(i.getDetalle())) : i.getDetalle();
                    modelo.addRow(new Object[]{i.getNombre(), detalle, i.isActivo() ? "activo" : "inactivo"});
                }
            });
        }

        private void abrirElegido() {
            int fila = TablaHelper.filaModelo(tabla);
            if (fila < 0) {
                return;
            }
            actual = items.get(fila);
            lblTitulo.setText(actual.getNombre());
            txtNombre.setText(actual.getNombre());
            txtDetalle.setText(actual.getDetalle());
            btnActivo.setText(actual.isActivo() ? "Desactivar" : "Activar");
            btnActivo.setVisible(true);
            aviso.ocultar();
        }

        private void limpiar() {
            actual = null;
            tabla.clearSelection();
            lblTitulo.setText("Nuevo registro");
            txtNombre.setText("");
            txtDetalle.setText("");
            btnActivo.setVisible(false);
            aviso.ocultar();
        }

        private void guardar() {
            String nombre = txtNombre.getText().trim();
            String detalle = txtDetalle.getText().trim();
            if (nombre.isEmpty()) {
                aviso.error("El nombre es obligatorio.");
                return;
            }
            if (tipo.detalleEsDinero()) {
                BigDecimal valor = Validador.dineroNoNegativo(detalle);
                if (valor == null) {
                    aviso.error("El " + tipo.getDetalle().toLowerCase() + " debe ser un número mayor o igual a 0.");
                    return;
                }
                detalle = valor.toPlainString();
            }
            ItemCatalogo item = new ItemCatalogo(actual == null ? 0 : actual.getId(), nombre, detalle,
                    actual == null || actual.isActivo());
            SegundoPlano.ejecutar(this, () -> servicio.guardar(tipo, item), id -> {
                aviso.exito("Guardado: " + nombre + ". Ya aparece en las listas de selección.");
                cargar();
            });
        }

        private void cambiarActivo() {
            if (actual == null) {
                return;
            }
            ItemCatalogo item = actual;
            boolean nuevo = !item.isActivo();
            SegundoPlano.ejecutar(this, () -> {
                servicio.cambiarActivo(tipo, item.getId(), nuevo);
                return null;
            }, x -> {
                aviso.info(item.getNombre() + (nuevo ? " quedó activo." : " quedó inactivo y ya no sale en las listas."));
                actual = new ItemCatalogo(item.getId(), item.getNombre(), item.getDetalle(), nuevo);
                btnActivo.setText(nuevo ? "Desactivar" : "Activar");
                cargar();
            });
        }
    }
}
