package vista.admin;

import modelo.Catalogo;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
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
import java.awt.Component;
import java.awt.FlowLayout;

/** Vista de una pestaña de catálogos: tabla a la izquierda y formulario a la derecha. */
public class PestanaCatalogo extends JPanel {
    private final Catalogo tipo;
    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final JTextField txtNombre = new JTextField();
    private final JTextField txtDetalle = new JTextField();
    private final JLabel lblTitulo = Estilos.subtitulo("Nuevo registro");
    private final Boton btnNuevo = Boton.secundario("Nuevo");
    private final Boton btnGuardar = Boton.primario("Guardar");
    private final Boton btnActivo = Boton.peligro("Desactivar");
    private final Aviso aviso = new Aviso();

    public PestanaCatalogo(Catalogo tipo) {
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
        add(Estilos.dosColumnas(TablaHelper.conScroll(tabla), armarFormulario(), 0.6), BorderLayout.CENTER);
    }

    private JComponent armarFormulario() {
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

    /** Llena el formulario con un registro de la tabla. */
    public void mostrarRegistro(String nombre, String detalle, boolean activo) {
        lblTitulo.setText(nombre);
        txtNombre.setText(nombre);
        txtDetalle.setText(detalle);
        btnActivo.setText(activo ? "Desactivar" : "Activar");
        btnActivo.setVisible(true);
        aviso.ocultar();
    }

    /** Deja el formulario listo para un registro nuevo. */
    public void limpiarFormulario() {
        tabla.clearSelection();
        lblTitulo.setText("Nuevo registro");
        txtNombre.setText("");
        txtDetalle.setText("");
        btnActivo.setVisible(false);
        aviso.ocultar();
    }

    public Catalogo getTipo() {
        return tipo;
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JTable getTabla() {
        return tabla;
    }

    public JTextField getTxtNombre() {
        return txtNombre;
    }

    public JTextField getTxtDetalle() {
        return txtDetalle;
    }

    public Boton getBtnNuevo() {
        return btnNuevo;
    }

    public Boton getBtnGuardar() {
        return btnGuardar;
    }

    public Boton getBtnActivo() {
        return btnActivo;
    }

    public Aviso getAviso() {
        return aviso;
    }
}
