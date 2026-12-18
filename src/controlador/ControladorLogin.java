package controlador;

import modelo.UsuarioLogin;
import seguridad.Sesion;
import servicio.UsuarioService;
import util.MensajesBD;
import vista.LoginFrame;
import vista.MainFrame;

import javax.swing.JOptionPane;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Controlador del inicio de sesión (HU-01).
 * Une la vista (LoginFrame) con el modelo (UsuarioService): escucha el botón, lee los campos,
 * le pregunta al modelo y le dice a la vista qué mostrar.
 */
public class ControladorLogin implements ActionListener {
    private final LoginFrame vista;
    private final UsuarioService modelo;

    public ControladorLogin(LoginFrame vista, UsuarioService modelo) {
        this.vista = vista;
        this.modelo = modelo;
        this.vista.getBtnIngresar().addActionListener(this);    // el controlador escucha el botón
    }

    /** Muestra la ventana. */
    public void iniciar() {
        vista.setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnIngresar()) {
            ingresar();
        }
    }

    private void ingresar() {
        String usuario = vista.getTxtUsuario().getText().trim();
        char[] clave = vista.getTxtClave().getPassword();
        if (usuario.isEmpty() || clave.length == 0) {
            vista.mostrarError("Escriba usuario y contraseña.");
            Arrays.fill(clave, ' ');
            return;
        }
        vista.mostrarError(" ");
        UsuarioLogin datos;
        try {
            datos = modelo.login(usuario, clave);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(vista, MensajesBD.traducir(ex), "Salud Vital", JOptionPane.WARNING_MESSAGE);
            return;
        } finally {
            Arrays.fill(clave, ' ');                           // borra la clave de la memoria
        }
        if (datos == null) {
            vista.mostrarError("Usuario o contraseña incorrectos.");   // mismo mensaje en ambos casos (HU-01 caso 2)
            vista.getTxtClave().setText("");
            return;
        }
        Sesion.iniciar(datos.getIdUsuario(), datos.getIdPersona(), datos.getNombreUsuario(), datos.getRol());
        vista.dispose();
        new MainFrame().setVisible(true);
    }
}
