package vista.admin;

import modelo.EmpleadoSinUsuario;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.Segmentado;
import vista.comun.TablaHelper;

import javax.swing.Box;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;

/**
 * Vista de usuarios y roles (HU-17): lista de usuarios y formulario para crear uno a un empleado.
 * Los eventos y la lógica están en controlador.ControladorUsuarios.
 */
public class UsuariosPanel extends Pantalla {
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Usuario", "Empleado", "Rol", "Estado");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Boton btnActivo = Boton.secundario("Desactivar");
    private final Aviso avisoLista = new Aviso();

    private final JComboBox<EmpleadoSinUsuario> cboEmpleado = new JComboBox<>();
    // CORRECCIÓN ENTREGA 1 (obs. 4): antes era un Chip de solo lectura con el rol "que sale del tipo de empleado".
    // Ahora el administrador elige el rol, porque recepcionista y administrador ya no son subtipos de EMPLEADO.
    // El orden de los botones es el mismo del enum Rol (RECEPCIONISTA, ADMINISTRADOR, DIRECTOR).
    private final Segmentado segRol = new Segmentado("Recepcionista", "Administrador", "Director");
    private final JTextField txtUsuario = new JTextField();
    private final JPasswordField txtClave = new JPasswordField();
    private final JPasswordField txtConfirmar = new JPasswordField();
    private final Aviso aviso = new Aviso();
    private final Boton btnCrear = Boton.primario("Crear usuario");

    public UsuariosPanel() {
        super("Usuarios y roles", "Cree usuarios para recepción, administración y dirección (HU-17).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarFormulario(), 0.58));
    }

    private JComponent armarLista() {
        TablaHelper.columnaChip(tabla, 2);
        TablaHelper.columnaChip(tabla, 3);
        TablaHelper.anchos(tabla, 18, 42, 22, 18);
        btnActivo.setEnabled(false);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        acciones.setOpaque(false);
        acciones.setAlignmentX(Component.LEFT_ALIGNMENT);
        acciones.add(btnActivo);
        JPanel abajo = new JPanel();
        abajo.setLayout(new javax.swing.BoxLayout(abajo, javax.swing.BoxLayout.Y_AXIS));
        abajo.setOpaque(false);
        abajo.add(acciones);
        abajo.add(Box.createVerticalStrut(8));
        abajo.add(avisoLista);
        abajo.add(Estilos.ayuda("Un usuario inactivo no puede iniciar sesión (HU-17 caso 3). Los médicos no tienen usuario."));

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(Estilos.subtitulo("Usuarios del sistema"), BorderLayout.NORTH);
        p.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        p.add(abajo, BorderLayout.SOUTH);
        return p;
    }

    private JComponent armarFormulario() {
        // CORRECCIÓN ENTREGA 1 (obs. 4): se quitó la fila "Rol asignado: (sale del tipo de empleado)"
        // y su método mostrarRol(); en su lugar va el selector de rol.

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnCrear);

        JPanel form = Estilos.tarjetaVertical();
        form.add(Estilos.subtitulo("Nuevo usuario"));
        form.add(Box.createVerticalStrut(14));
        form.add(Estilos.campo("Empleado sin usuario", cboEmpleado));
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.campo("Rol", segRol));                    // CORRECCIÓN ENTREGA 1 (obs. 4)
        form.add(Estilos.ayuda("El rol define qué pantallas puede abrir el usuario. Es un dato del usuario, no del empleado."));
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.campo("Nombre de usuario", txtUsuario));
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.rejilla(2,
                Estilos.campo("Contraseña", txtClave),
                Estilos.campo("Confirmar contraseña", txtConfirmar)));
        form.add(Estilos.ayuda("De la contraseña solo se guarda su hash y nunca se muestra. El nombre de usuario no se puede repetir."));
        form.add(Box.createVerticalStrut(12));
        form.add(aviso);
        form.add(Box.createVerticalStrut(12));
        form.add(botones);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(form, BorderLayout.NORTH);
        return derecha;
    }

    /** Deja el formulario vacío después de crear un usuario. */
    public void limpiarFormulario() {
        txtUsuario.setText("");
        txtClave.setText("");
        txtConfirmar.setText("");
        segRol.setSeleccion(0);
    }

    public DefaultTableModel getModelo() {
        return modelo;
    }

    public JTable getTabla() {
        return tabla;
    }

    public Boton getBtnActivo() {
        return btnActivo;
    }

    public Aviso getAvisoLista() {
        return avisoLista;
    }

    public JComboBox<EmpleadoSinUsuario> getCboEmpleado() {
        return cboEmpleado;
    }

    public Segmentado getSegRol() {
        return segRol;
    }

    public JTextField getTxtUsuario() {
        return txtUsuario;
    }

    public JPasswordField getTxtClave() {
        return txtClave;
    }

    public JPasswordField getTxtConfirmar() {
        return txtConfirmar;
    }

    public Aviso getAviso() {
        return aviso;
    }

    public Boton getBtnCrear() {
        return btnCrear;
    }
}
