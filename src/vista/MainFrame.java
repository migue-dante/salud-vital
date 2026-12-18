package vista;

import seguridad.Rol;
import seguridad.Sesion;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Vista principal: menú lateral azul con solo las opciones del perfil (HU-01 casos 3 y 4)
 * y las pantallas en un CardLayout, como en los mockups.
 * Qué pantallas lleva y qué pasa al oprimir cada botón lo decide controlador.ControladorPrincipal.
 */
public class MainFrame extends JFrame {
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
    private final JPanel menu = new JPanel();
    private final Map<String, Boton> botones = new LinkedHashMap<>();
    private final Boton btnSalir = new Boton("Cerrar sesión", Boton.Tipo.MENU);

    public MainFrame() {
        super("Salud Vital · " + Sesion.getNombreUsuario());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1024, 640));          // cabe en pantallas de portátil (1366x768)
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);                   // abre maximizada; al restaurar queda 1280x760

        armarMenu();
        btnSalir.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new java.awt.Color(0x3A73A3), 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        btnSalir.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnSalir.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        add(menu, BorderLayout.WEST);
        add(contenido, BorderLayout.CENTER);
    }

    /** Agrega una pantalla con su botón en el menú. */
    public void agregarPantalla(String nombre, Pantalla pantalla) {
        contenido.add(pantalla, nombre);
        Boton boton = new Boton(nombre, Boton.Tipo.MENU);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        botones.put(nombre, boton);
        menu.add(boton);
        menu.add(Box.createVerticalStrut(4));
    }

    /** Después de la última pantalla: empuja "Cerrar sesión" al fondo del menú. */
    public void terminarMenu() {
        menu.add(Box.createVerticalGlue());
        menu.add(btnSalir);
    }

    /** Cambia de pantalla y marca la opción del menú. */
    public void mostrar(String nombre) {
        tarjetas.show(contenido, nombre);
        for (Map.Entry<String, Boton> opcion : botones.entrySet()) {
            opcion.getValue().setActivo(opcion.getKey().equals(nombre));
        }
    }

    /** Los botones del menú, por nombre de pantalla, en el orden en que se agregaron. */
    public Map<String, Boton> getBotonesMenu() {
        return botones;
    }

    public Boton getBtnSalir() {
        return btnSalir;
    }

    /** Encabezado del menú: nombre del centro, tarjeta del perfil y el rótulo MENÚ. */
    private void armarMenu() {
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBackground(Estilos.AZUL);
        menu.setBorder(BorderFactory.createEmptyBorder(24, 14, 18, 14));
        menu.setPreferredSize(new Dimension(230, 0));

        JLabel centro = Estilos.etiqueta("CENTRO MÉDICO", Font.BOLD, 10f, Estilos.MENU_SUAVE);
        JLabel nombre = Estilos.etiqueta("Salud Vital", Font.BOLD, 22f, java.awt.Color.WHITE);
        centro.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        nombre.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        menu.add(centro);
        menu.add(nombre);
        menu.add(Box.createVerticalStrut(20));

        JPanel perfil = new JPanel();
        perfil.setLayout(new BoxLayout(perfil, BoxLayout.Y_AXIS));
        perfil.setBackground(Estilos.AZUL_MEDIO);
        perfil.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 3, 0, 0, Estilos.TURQUESA),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        perfil.setAlignmentX(Component.LEFT_ALIGNMENT);
        perfil.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        perfil.add(Estilos.etiqueta(nombrePerfil(Sesion.getRol()), Font.BOLD, 13f, java.awt.Color.WHITE));
        perfil.add(Estilos.etiqueta("usuario: " + Sesion.getNombreUsuario(), Font.PLAIN, 11f, Estilos.MENU_SUAVE));
        menu.add(perfil);
        menu.add(Box.createVerticalStrut(16));

        JLabel rotulo = Estilos.etiqueta("MENÚ", Font.BOLD, 10f, Estilos.MENU_SUAVE);
        rotulo.setBorder(BorderFactory.createEmptyBorder(0, 10, 6, 0));
        menu.add(rotulo);
    }

    private static String nombrePerfil(Rol rol) {
        switch (rol) {
            case RECEPCIONISTA:
                return "Recepcionista";
            case ADMINISTRADOR:
                return "Administrador";
            case DIRECTOR:
                return "Dirección";
            default:
                return "";
        }
    }
}
