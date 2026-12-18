package vista;

import seguridad.Rol;
import seguridad.Sesion;
import vista.admin.CatalogosPanel;
import vista.admin.ConveniosPanel;
import vista.admin.MedicosPanel;
import vista.admin.TarifasPanel;
import vista.admin.UsuariosPanel;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.direccion.ReportesPanel;
import vista.recepcion.AtencionPanel;
import vista.recepcion.CitasPanel;
import vista.recepcion.CostosPanel;
import vista.recepcion.DisponibilidadPanel;
import vista.recepcion.PacientesPanel;
import vista.recepcion.TurnosPanel;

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
 * Ventana principal: menú lateral azul con solo las opciones del perfil (HU-01 casos 3 y 4)
 * y las pantallas en un CardLayout, como en los mockups.
 */
public class MainFrame extends JFrame {
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
    private final JPanel menu = new JPanel();
    private final Map<String, Boton> botones = new LinkedHashMap<>();
    private final Map<String, Pantalla> pantallas = new LinkedHashMap<>();

    public MainFrame() {
        super("Salud Vital · " + Sesion.getNombreUsuario());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1024, 640));          // cabe en pantallas de portátil (1366x768)
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);                   // abre maximizada; al restaurar queda 1280x760

        armarMenu();
        switch (Sesion.getRol()) {
            case RECEPCIONISTA:
                CitasPanel citas = new CitasPanel();
                AtencionPanel atencion = new AtencionPanel();
                agregar("Pacientes", new PacientesPanel());
                agregar("Disponibilidad", new DisponibilidadPanel((especialidad, franja) -> {
                    citas.prellenar(especialidad, franja);        // la franja elegida pasa a Citas
                    mostrar("Citas");
                }));
                agregar("Costos", new CostosPanel(() -> mostrar("Pacientes")));
                agregar("Citas", citas);
                agregar("Turnos", new TurnosPanel(() -> mostrar("Atención y caja")));
                agregar("Atención y caja", atencion);
                break;
            case ADMINISTRADOR:
                agregar("Médicos", new MedicosPanel());
                agregar("Catálogos", new CatalogosPanel());
                agregar("Tarifas", new TarifasPanel());
                agregar("Convenios", new ConveniosPanel());
                agregar("Usuarios", new UsuariosPanel());
                break;
            case DIRECTOR:
                agregar("Reportes", new ReportesPanel());
                break;
        }

        Boton salir = new Boton("Cerrar sesión", Boton.Tipo.MENU);
        salir.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new java.awt.Color(0x3A73A3), 1, true),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        salir.setAlignmentX(Component.LEFT_ALIGNMENT);
        salir.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        salir.addActionListener(e -> {
            Sesion.cerrar();
            dispose();
            new LoginFrame().setVisible(true);
        });
        menu.add(Box.createVerticalGlue());
        menu.add(salir);

        add(menu, BorderLayout.WEST);
        add(contenido, BorderLayout.CENTER);
        mostrar(botones.keySet().iterator().next());   // abre la primera opción del perfil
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

    private void agregar(String nombre, Pantalla pantalla) {
        contenido.add(pantalla, nombre);
        pantallas.put(nombre, pantalla);
        Boton boton = new Boton(nombre, Boton.Tipo.MENU);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        boton.addActionListener(e -> mostrar(nombre));
        botones.put(nombre, boton);
        menu.add(boton);
        menu.add(Box.createVerticalStrut(4));
    }

    /** Cambia de pantalla, marca la opción del menú y le avisa a la pantalla para que recargue. */
    private void mostrar(String nombre) {
        tarjetas.show(contenido, nombre);
        botones.forEach((n, b) -> b.setActivo(n.equals(nombre)));
        pantallas.get(nombre).alMostrar();
    }
}
