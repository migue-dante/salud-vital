package vista.admin;

import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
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

/**
 * Vista de tarifas de consulta (HU-13): elegir un tipo de consulta y cambiar su costo.
 * Los eventos y la lógica están en controlador.ControladorTarifas.
 */
public class TarifasPanel extends Pantalla {
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Tipo de consulta", "Costo vigente");
    private final JTable tabla = TablaHelper.tabla(modelo);

    private final JLabel lblNombre = Estilos.etiqueta("Elija un tipo de consulta", Font.BOLD, 19f, Estilos.AZUL);
    private final JLabel lblVigente = Estilos.etiqueta("—", Font.BOLD, 15f, Estilos.TEXTO);
    private final JTextField txtNuevo = new JTextField();
    private final Boton btnGuardar = Boton.primario("Guardar costo");
    private final Boton btnDescartar = Boton.secundario("Descartar");
    private final Aviso aviso = new Aviso();

    public TarifasPanel() {
        super("Tarifas de consulta", "Cambie el costo de cada tipo de consulta (HU-13).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarEditor(), 0.58));
    }

    private JComponent armarLista() {
        TablaHelper.columnaDerecha(tabla, 1);
        TablaHelper.anchos(tabla, 64, 36);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(Estilos.subtitulo("Tipos de consulta"), BorderLayout.NORTH);
        p.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        p.add(Estilos.ayuda("El precio de los servicios adicionales (laboratorio, rayos X, vacunas) se cambia en Catálogos."),
                BorderLayout.SOUTH);
        return p;
    }

    private JComponent armarEditor() {
        btnGuardar.setEnabled(false);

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

    /** Muestra el tipo elegido en el editor. */
    public void mostrarTipo(String nombre, String costoVigente, String costoParaEditar) {
        lblNombre.setText(nombre);
        lblVigente.setText(costoVigente);
        txtNuevo.setText(costoParaEditar);
    }

    public void setCostoVigente(String costo) {
        lblVigente.setText(costo);
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JTable getTabla() {
        return tabla;
    }

    public JTextField getTxtNuevo() {
        return txtNuevo;
    }

    public Boton getBtnGuardar() {
        return btnGuardar;
    }

    public Boton getBtnDescartar() {
        return btnDescartar;
    }

    public Aviso getAviso() {
        return aviso;
    }
}
