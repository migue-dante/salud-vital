package vista;

import modelo.UsuarioLogin;
import seguridad.Sesion;
import servicio.UsuarioService;
import util.MensajesBD;
import vista.comun.Estilos;
import vista.comun.FormHelper;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/** Ventana de inicio de sesión (HU-01). La lógica vive en UsuarioService. */
public class LoginFrame extends JFrame {
    private final UsuarioService usuarioService = new UsuarioService();
    private final JTextField txtUsuario = new JTextField(18);
    private final JPasswordField txtClave = new JPasswordField(18);
    private final JButton btnIngresar = new JButton("Ingresar");
    private final JLabel lblError = new JLabel(" ");

    public LoginFrame() {
        super("Salud Vital · Iniciar sesión");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        lblError.setForeground(new Color(0xB00020));

        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));
        contenido.add(Estilos.titulo("Centro Médico Salud Vital"), BorderLayout.NORTH);
        contenido.add(new FormHelper()
                .campo("Usuario:", txtUsuario)
                .campo("Contraseña:", txtClave)
                .botones(btnIngresar)
                .panel(), BorderLayout.CENTER);
        contenido.add(lblError, BorderLayout.SOUTH);
        setContentPane(contenido);

        getRootPane().setDefaultButton(btnIngresar);     // Enter también ingresa
        btnIngresar.addActionListener(e -> ingresar());
        pack();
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
        new SwingWorker<Optional<UsuarioLogin>, Void>() {
            @Override
            protected Optional<UsuarioLogin> doInBackground() throws Exception {
                try {
                    return usuarioService.login(usuario, clave);
                } finally {
                    Arrays.fill(clave, ' ');            // borra la clave de la memoria
                }
            }

            @Override
            protected void done() {
                btnIngresar.setEnabled(true);
                try {
                    Optional<UsuarioLogin> u = get();
                    if (u.isEmpty()) {
                        lblError.setText("Usuario o contraseña incorrectos.");   // mismo mensaje en ambos casos
                        txtClave.setText("");
                        return;
                    }
                    UsuarioLogin datos = u.get();
                    Sesion.iniciar(datos.idUsuario(), datos.idPersona(), datos.nombreUsuario(), datos.rol());
                    dispose();
                    new MainFrame().setVisible(true);
                } catch (InterruptedException | ExecutionException ex) {
                    Throwable causa = ex.getCause();
                    lblError.setText(causa instanceof SQLException sql
                            ? MensajesBD.traducir(sql)
                            : "No se pudo iniciar sesión.");
                }
            }
        }.execute();
    }
}
