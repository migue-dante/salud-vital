package controlador;

import modelo.EmpleadoSinUsuario;
import modelo.UsuarioNuevo;
import modelo.UsuarioResumen;
import seguridad.Rol;
import servicio.UsuarioService;
import vista.admin.UsuariosPanel;
import vista.comun.MensajeError;
import vista.comun.TablaHelper;

import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Controlador de usuarios y roles (HU-17). */
public class ControladorUsuarios implements ControladorPantalla, ActionListener, ListSelectionListener {
    private final UsuariosPanel vista;
    private final UsuarioService modelo;
    private List<UsuarioResumen> lista = new ArrayList<>();

    public ControladorUsuarios(UsuariosPanel vista, UsuarioService modelo) {
        this.vista = vista;
        this.modelo = modelo;
        this.vista.getTabla().getSelectionModel().addListSelectionListener(this);
        this.vista.getBtnActivo().addActionListener(this);
        this.vista.getBtnCrear().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnCrear()) {
            crear();
        } else if (e.getSource() == vista.getBtnActivo()) {
            cambiarActivo();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        UsuarioResumen u = elegido();
        vista.getBtnActivo().setEnabled(u != null);
        vista.getBtnActivo().setText(u != null && !u.isActivo() ? "Activar" : "Desactivar");
    }

    private static String textoRol(Rol rol) {
        switch (rol) {
            case RECEPCIONISTA:
                return "recepcionista";
            case ADMINISTRADOR:
                return "administrador";
            case DIRECTOR:
                return "director";
            default:
                return "";
        }
    }

    private void cargar() {
        List<EmpleadoSinUsuario> empleados;
        try {
            lista = modelo.listar();
            empleados = modelo.empleadosSinUsuario();
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        pintarLista();
        vista.getCboEmpleado().removeAllItems();
        for (EmpleadoSinUsuario emp : empleados) {
            vista.getCboEmpleado().addItem(emp);
        }
    }

    private void pintarLista() {
        vista.getModelo().setRowCount(0);
        for (UsuarioResumen u : lista) {
            vista.getModelo().addRow(new Object[]{u.getNombreUsuario(), u.getEmpleado(), textoRol(u.getRol()),
                    u.isActivo() ? "activo" : "inactivo"});
        }
    }

    private UsuarioResumen elegido() {
        int fila = TablaHelper.filaModelo(vista.getTabla());
        return fila < 0 ? null : lista.get(fila);
    }

    private void crear() {
        EmpleadoSinUsuario emp = (EmpleadoSinUsuario) vista.getCboEmpleado().getSelectedItem();
        String usuario = vista.getTxtUsuario().getText().trim();
        char[] clave = vista.getTxtClave().getPassword();
        char[] confirmar = vista.getTxtConfirmar().getPassword();
        try {
            if (emp == null || usuario.isEmpty()) {
                vista.getAviso().error("Elija el empleado y escriba el nombre de usuario.");
                return;
            }
            if (clave.length < 4) {
                vista.getAviso().error("La contraseña debe tener al menos 4 caracteres.");
                return;
            }
            if (!Arrays.equals(clave, confirmar)) {
                vista.getAviso().error("Las dos contraseñas no coinciden.");
                return;
            }
            // CORRECCIÓN ENTREGA 1 (obs. 4): el rol es el que elige el administrador, no el subtipo del empleado.
            Rol rol = Rol.values()[vista.getSegRol().getSeleccion()];
            UsuarioNuevo nuevo = new UsuarioNuevo(emp.getIdPersona(), usuario, clave, rol);   // un rol (HU-17 caso 1)
            modelo.crear(nuevo);
            vista.getAviso().exito("Usuario " + usuario + " creado con rol " + textoRol(rol) + ".");
            vista.limpiarFormulario();
            cargar();
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
        } finally {
            Arrays.fill(clave, ' ');                       // borra las claves de la memoria
            Arrays.fill(confirmar, ' ');
        }
    }

    private void cambiarActivo() {
        UsuarioResumen u = elegido();
        if (u == null) {
            return;
        }
        boolean nuevo = !u.isActivo();
        try {
            modelo.cambiarActivo(u.getIdUsuario(), nuevo);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        for (int i = 0; i < lista.size(); i++) {
            UsuarioResumen v = lista.get(i);
            if (v.getIdUsuario() == u.getIdUsuario()) {
                lista.set(i, new UsuarioResumen(v.getIdUsuario(), v.getNombreUsuario(), v.getEmpleado(), v.getRol(), nuevo));
            }
        }
        pintarLista();
        vista.getAvisoLista().info("El usuario " + u.getNombreUsuario()
                + (nuevo ? " quedó activo." : " quedó inactivo y ya no puede entrar."));
    }
}
