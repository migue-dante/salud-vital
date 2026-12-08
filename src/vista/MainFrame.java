package vista;

import seguridad.Sesion;
import vista.admin.CatalogosPanel;
import vista.admin.ConveniosPanel;
import vista.admin.MedicosPanel;
import vista.admin.TarifasPanel;
import vista.admin.UsuariosPanel;
import vista.comun.Estilos;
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
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;

/** Ventana principal: menú lateral con solo las opciones del perfil y las pantallas en un CardLayout. */
public class MainFrame extends JFrame {
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
    private final JPanel menu = new JPanel();

    public MainFrame() {
        super("Salud Vital · " + Sesion.getNombreUsuario());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 720);
        setLocationRelativeTo(null);

        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
        JLabel perfil = new JLabel("Perfil: " + Sesion.getRol().name().toLowerCase());
        perfil.setForeground(Estilos.AZUL);
        perfil.setAlignmentX(Component.LEFT_ALIGNMENT);
        menu.add(perfil);
        menu.add(Box.createVerticalStrut(12));

        switch (Sesion.getRol()) {
            case RECEPCIONISTA -> {
                agregar("Pacientes", new PacientesPanel());
                agregar("Disponibilidad", new DisponibilidadPanel());
                agregar("Costos", new CostosPanel());
                agregar("Citas", new CitasPanel());
                agregar("Turnos", new TurnosPanel());
                agregar("Atención y caja", new AtencionPanel());
            }
            case ADMINISTRADOR -> {
                agregar("Médicos", new MedicosPanel());
                agregar("Catálogos", new CatalogosPanel());
                agregar("Tarifas", new TarifasPanel());
                agregar("Convenios", new ConveniosPanel());
                agregar("Usuarios", new UsuariosPanel());
            }
            case DIRECTOR -> agregar("Reportes", new ReportesPanel());
        }

        JButton salir = new JButton("Cerrar sesión");
        salir.setAlignmentX(Component.LEFT_ALIGNMENT);
        salir.addActionListener(e -> {
            Sesion.cerrar();
            dispose();
            new LoginFrame().setVisible(true);
        });
        menu.add(Box.createVerticalGlue());
        menu.add(salir);

        add(menu, BorderLayout.WEST);
        add(contenido, BorderLayout.CENTER);
    }

    private void agregar(String nombre, JPanel panel) {
        contenido.add(panel, nombre);
        JButton boton = new JButton(nombre);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        boton.addActionListener(e -> tarjetas.show(contenido, nombre));
        menu.add(boton);
        menu.add(Box.createVerticalStrut(6));
    }
}
