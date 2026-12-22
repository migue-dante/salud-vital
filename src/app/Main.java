package app;

import controlador.ControladorLogin;
import servicio.UsuarioService;
import vista.LoginFrame;
import vista.comun.Estilos;

import javax.swing.UIManager;

/** Punto de entrada: arma la vista y el modelo del login y se los entrega a su controlador. */
public class Main {

    public static void main(String[] args) {
        Estilos.instalar();                                    // colores de los mockups, antes de Nimbus
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");   // aspecto más moderno
        } catch (Exception e) {
            // si falla, se queda el aspecto por defecto
        }
        LoginFrame vista = new LoginFrame();
        UsuarioService modelo = new UsuarioService();
        ControladorLogin controlador = new ControladorLogin(vista, modelo);
        controlador.iniciar();
    }
}
