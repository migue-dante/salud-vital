package vista.admin;

import modelo.EmpleadoSinUsuario;
import modelo.UsuarioNuevo;
import modelo.UsuarioResumen;
import seguridad.Rol;
import servicio.UsuarioService;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.Chip;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.SegundoPlano;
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
import java.awt.Font;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Usuarios y roles (HU-17): lista de usuarios y formulario para crear uno a un empleado. */
public class UsuariosPanel extends Pantalla {
    private final UsuarioService servicio = new UsuarioService();

    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Usuario", "Empleado", "Rol", "Estado");
    private final JTable tabla = TablaHelper.tabla(modelo);
    private final Boton btnActivo = Boton.secundario("Desactivar");
    private final Aviso avisoLista = new Aviso();
    private List<UsuarioResumen> lista = new ArrayList<>();

    private final JComboBox<EmpleadoSinUsuario> cboEmpleado = new JComboBox<>();
    private final Chip chipRol = new Chip();
    private final JTextField txtUsuario = new JTextField();
    private final JPasswordField txtClave = new JPasswordField();
    private final JPasswordField txtConfirmar = new JPasswordField();
    private final Aviso aviso = new Aviso();
    private final Boton btnCrear = Boton.primario("Crear usuario");

    public UsuariosPanel() {
        super("Usuarios y roles", "Cree usuarios para recepción, administración y dirección (HU-17).");
        setCuerpo(Estilos.dosColumnas(armarLista(), armarFormulario(), 0.58));
    }

    @Override
    public void alMostrar() {
        cargar();
    }

    private JComponent armarLista() {
        TablaHelper.columnaChip(tabla, 2);
        TablaHelper.columnaChip(tabla, 3);
        TablaHelper.anchos(tabla, 18, 42, 22, 18);
        tabla.getSelectionModel().addListSelectionListener(e -> {
            UsuarioResumen u = elegido();
            btnActivo.setEnabled(u != null);
            btnActivo.setText(u != null && !u.activo() ? "Activar" : "Desactivar");
        });
        btnActivo.setEnabled(false);
        btnActivo.addActionListener(e -> cambiarActivo());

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
        cboEmpleado.addActionListener(e -> mostrarRol());
        btnCrear.addActionListener(e -> crear());

        JPanel filaRol = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filaRol.setOpaque(false);
        filaRol.setAlignmentX(Component.LEFT_ALIGNMENT);
        filaRol.add(Estilos.etiqueta("Rol asignado:", Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
        filaRol.add(chipRol);
        filaRol.add(Estilos.etiqueta("(sale del tipo de empleado)", Font.PLAIN, 11f, Estilos.TEXTO_SUAVE));

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnCrear);

        JPanel form = Estilos.tarjetaVertical();
        form.add(Estilos.subtitulo("Nuevo usuario"));
        form.add(Box.createVerticalStrut(14));
        form.add(Estilos.campo("Empleado sin usuario", cboEmpleado));
        form.add(Box.createVerticalStrut(10));
        form.add(filaRol);
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.campo("Nombre de usuario", txtUsuario));
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.rejilla(2,
                Estilos.campo("Contraseña", txtClave),
                Estilos.campo("Confirmar contraseña", txtConfirmar)));
        form.add(Estilos.ayuda("La contraseña se guarda cifrada y nunca se muestra. El nombre de usuario no se puede repetir."));
        form.add(Box.createVerticalStrut(12));
        form.add(aviso);
        form.add(Box.createVerticalStrut(12));
        form.add(botones);

        JPanel derecha = new JPanel(new BorderLayout());
        derecha.setOpaque(false);
        derecha.add(form, BorderLayout.NORTH);
        return derecha;
    }

    private static String textoRol(Rol rol) {
        return switch (rol) {
            case RECEPCIONISTA -> "recepcionista";
            case ADMINISTRADOR -> "administrador";
            case DIRECTOR -> "director";
        };
    }

    private void cargar() {
        SegundoPlano.ejecutar(this, () -> new Object[]{servicio.listar(), servicio.empleadosSinUsuario()}, d -> {
            @SuppressWarnings("unchecked") List<UsuarioResumen> us = (List<UsuarioResumen>) d[0];
            @SuppressWarnings("unchecked") List<EmpleadoSinUsuario> emps = (List<EmpleadoSinUsuario>) d[1];
            lista = new ArrayList<>(us);
            pintarLista();
            cboEmpleado.removeAllItems();
            emps.forEach(cboEmpleado::addItem);
            mostrarRol();
        });
    }

    private void pintarLista() {
        modelo.setRowCount(0);
        for (UsuarioResumen u : lista) {
            modelo.addRow(new Object[]{u.nombreUsuario(), u.empleado(), textoRol(u.rol()), u.activo() ? "activo" : "inactivo"});
        }
    }

    private void mostrarRol() {
        EmpleadoSinUsuario e = (EmpleadoSinUsuario) cboEmpleado.getSelectedItem();
        chipRol.setVisible(e != null);
        if (e != null) {
            chipRol.setTexto(textoRol(e.rol()));
        }
    }

    private UsuarioResumen elegido() {
        int fila = TablaHelper.filaModelo(tabla);
        return fila < 0 ? null : lista.get(fila);
    }

    private void crear() {
        EmpleadoSinUsuario e = (EmpleadoSinUsuario) cboEmpleado.getSelectedItem();
        String usuario = txtUsuario.getText().trim();
        char[] clave = txtClave.getPassword();
        char[] confirmar = txtConfirmar.getPassword();
        try {
            if (e == null || usuario.isEmpty()) {
                aviso.error("Elija el empleado y escriba el nombre de usuario.");
                return;
            }
            if (clave.length < 4) {
                aviso.error("La contraseña debe tener al menos 4 caracteres.");
                return;
            }
            if (!Arrays.equals(clave, confirmar)) {
                aviso.error("Las dos contraseñas no coinciden.");
                return;
            }
        } finally {
            Arrays.fill(confirmar, ' ');
        }
        UsuarioNuevo nuevo = new UsuarioNuevo(e.idPersona(), usuario, clave, e.rol());   // exactamente un rol (HU-17 caso 1)
        btnCrear.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> servicio.crear(nuevo), id -> {
            aviso.exito("Usuario " + usuario + " creado con rol " + textoRol(e.rol()) + ".");
            txtUsuario.setText("");
            txtClave.setText("");
            txtConfirmar.setText("");
            cargar();
        }, () -> {
            Arrays.fill(clave, ' ');                    // borra la clave de la memoria
            btnCrear.setEnabled(true);
        });
    }

    private void cambiarActivo() {
        UsuarioResumen u = elegido();
        if (u == null) {
            return;
        }
        boolean nuevo = !u.activo();
        SegundoPlano.ejecutar(this, () -> {
            servicio.cambiarActivo(u.idUsuario(), nuevo);
            return null;
        }, x -> {
            lista.replaceAll(v -> v.idUsuario() == u.idUsuario()
                    ? new UsuarioResumen(v.idUsuario(), v.nombreUsuario(), v.empleado(), v.rol(), nuevo) : v);
            pintarLista();
            avisoLista.info("El usuario " + u.nombreUsuario() + (nuevo ? " quedó activo." : " quedó inactivo y ya no puede entrar."));
        });
    }
}
