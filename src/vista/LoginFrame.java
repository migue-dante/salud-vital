package vista;

import modelo.UsuarioLogin;
import seguridad.Sesion;
import servicio.UsuarioService;
import vista.comun.Boton;
import vista.comun.Estilos;
import vista.comun.SegundoPlano;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Arrays;
import java.util.Optional;

/** Ventana de inicio de sesión (HU-01), como el mockup "Login". La lógica vive en UsuarioService. */
public class LoginFrame extends JFrame {
    private final UsuarioService usuarioService = new UsuarioService();
    private final JTextField txtUsuario = new JTextField();
    private final JPasswordField txtClave = new JPasswordField();
    private final Boton btnIngresar = Boton.primario("Ingresar");
    private final JLabel lblError = Estilos.etiqueta(" ", Font.PLAIN, 12f, new Color(0xB3261E));

    public LoginFrame() {
        super("Salud Vital · Iniciar sesión");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        // Franja azul de arriba con el nombre del centro y la raya turquesa
        JPanel cabecera = new JPanel();
        cabecera.setLayout(new BoxLayout(cabecera, BoxLayout.Y_AXIS));
        cabecera.setBackground(Estilos.AZUL);
        cabecera.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 4, 0, Estilos.TURQUESA),
                BorderFactory.createEmptyBorder(26, 36, 22, 36)));
        cabecera.add(Estilos.etiqueta("CENTRO MÉDICO", Font.BOLD, 11f, Estilos.MENU_SUAVE));
        cabecera.add(Estilos.etiqueta("Salud Vital", Font.BOLD, 30f, Color.WHITE));

        // Formulario con las etiquetas encima de los campos
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(26, 36, 10, 36));
        for (JTextField campo : new JTextField[]{txtUsuario, txtClave}) {
            campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            campo.setPreferredSize(new Dimension(320, 38));
        }
        form.add(Estilos.campo("Usuario", txtUsuario));
        form.add(Box.createVerticalStrut(12));
        form.add(Estilos.campo("Contraseña", txtClave));
        form.add(Box.createVerticalStrut(8));
        form.add(lblError);
        form.add(Box.createVerticalStrut(12));
        btnIngresar.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnIngresar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnIngresar.setFont(btnIngresar.getFont().deriveFont(15f));
        form.add(btnIngresar);

        JPanel pie = new JPanel(new BorderLayout());
        pie.setBackground(Color.WHITE);
        pie.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(0, 36, 22, 36),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xE1E6EB)),
                        BorderFactory.createEmptyBorder(12, 0, 0, 0))));
        if (UsuarioService.usaDatosDePrueba()) {
            pie.add(Estilos.etiqueta("Prueba: recepcion, admin o director · clave 1234",
                    Font.PLAIN, 12f, Estilos.TEXTO_SUAVE), BorderLayout.CENTER);
        }

        JPanel todo = new JPanel(new BorderLayout());
        todo.setBackground(Color.WHITE);
        todo.add(cabecera, BorderLayout.NORTH);
        JPanel centro = new JPanel(new BorderLayout());      // NORTH: el BoxLayout no estira los campos
        centro.setBackground(Color.WHITE);
        centro.add(form, BorderLayout.NORTH);
        todo.add(centro, BorderLayout.CENTER);
        todo.add(pie, BorderLayout.SOUTH);
        setContentPane(todo);

        getRootPane().setDefaultButton(btnIngresar);     // Enter también ingresa
        btnIngresar.addActionListener(e -> ingresar());
        pack();
        setSize(Math.max(getWidth(), 440), getHeight());
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void ingresar() {
        String usuario = txtUsuario.getText().trim();
        char[] clave = txtClave.getPassword();
        if (usuario.isEmpty() || clave.length == 0) {
            lblError.setText("Escriba usuario y contraseña.");
            Arrays.fill(clave, ' ');
            return;
        }
        btnIngresar.setEnabled(false);
        lblError.setText(" ");
        SegundoPlano.ejecutar(this, () -> {
            try {
                return usuarioService.login(usuario, clave);
            } finally {
                Arrays.fill(clave, ' ');                // borra la clave de la memoria
            }
        }, (Optional<UsuarioLogin> u) -> {
            if (u.isEmpty()) {
                lblError.setText("Usuario o contraseña incorrectos.");   // mismo mensaje en ambos casos (HU-01 caso 2)
                txtClave.setText("");
                return;
            }
            UsuarioLogin datos = u.get();
            Sesion.iniciar(datos.idUsuario(), datos.idPersona(), datos.nombreUsuario(), datos.rol());
            dispose();
            new MainFrame().setVisible(true);
        }, () -> btnIngresar.setEnabled(true));
    }
}
