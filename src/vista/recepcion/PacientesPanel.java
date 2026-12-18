package vista.recepcion;

import modelo.Catalogo;
import modelo.ConvenioResumen;
import modelo.ItemCatalogo;
import modelo.PacienteNuevo;
import modelo.SubtipoPaciente;
import modelo.PacienteResumen;
import servicio.CatalogoService;
import servicio.ConvenioService;
import servicio.PacienteService;
import util.MensajesBD;
import util.Validador;
import vista.comun.Aviso;
import vista.comun.Boton;
import vista.comun.CampoFecha;
import vista.comun.Estilos;
import vista.comun.Pantalla;
import vista.comun.Segmentado;
import vista.comun.SegundoPlano;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** Pacientes (HU-05): buscar a la izquierda y registrar a la derecha, como el mockup "Recepción · Pacientes". */
public class PacientesPanel extends Pantalla {
    private final PacienteService servicio = new PacienteService();
    private final CatalogoService catalogos = new CatalogoService();
    private final ConvenioService convenios = new ConvenioService();

    // Búsqueda
    private final JTextField txtBuscar = new JTextField();
    private final Boton btnBuscar = Boton.oscuro("Buscar");
    private final DefaultTableModel modelo = TablaHelper.modeloSoloLectura("Documento", "Nombre", "Categoría");
    private final JLabel lblResultado = Estilos.ayuda("Escriba al menos 3 caracteres.");

    // Formulario: identificación y contacto
    private final JComboBox<String> cboTipoDoc = new JComboBox<>(new String[]{"CC", "TI", "CE", "PA", "RC"});
    private final JTextField txtDocumento = new JTextField();
    private final JTextField txtPrimerNombre = new JTextField();
    private final JTextField txtSegundoNombre = new JTextField();
    private final JTextField txtPrimerApellido = new JTextField();
    private final JTextField txtSegundoApellido = new JTextField();
    private final JTextField txtNacimiento = new JTextField();
    private final JComboBox<String> cboSexo = new JComboBox<>(new String[]{"Femenino", "Masculino"});
    private final JTextField txtTelefonos = new JTextField();
    private final JTextField txtCorreo = new JTextField();
    private final JTextField txtCalle = new JTextField();
    private final JTextField txtBarrio = new JTextField();
    private final JTextField txtCiudad = new JTextField("Tuluá");

    // Formulario: categoría (cada una pide datos distintos: HU-05 casos 1 y 2)
    private final Segmentado segCategoria = new Segmentado("Afiliado", "Particular", "Convenio");
    private final CardLayout tarjetasCategoria = new CardLayout();
    private final JPanel panelCategoria = new JPanel(tarjetasCategoria);
    private final JComboBox<ItemCatalogo> cboAseguradora = new JComboBox<>();
    private final JTextField txtNumAfiliacion = new JTextField();
    private final CampoFecha txtFechaAfiliacion = new CampoFecha(LocalDate.now());
    private final JComboBox<ConvenioResumen> cboConvenio = new JComboBox<>();

    // Formulario: codeudor opcional (HU-05 caso 5)
    private final JTextField txtCodeudor = new JTextField();
    private final JLabel lblCodeudor = Estilos.ayuda("Opcional. Debe ser otro paciente ya registrado.");
    private PacienteResumen codeudor;

    private final Aviso aviso = new Aviso();
    private final Boton btnRegistrar = Boton.primario("Registrar paciente");

    public PacientesPanel() {
        super("Pacientes", "Busque un paciente o registre uno nuevo con su categoría (HU-05).");
        setCuerpo(Estilos.dosColumnas(armarBusqueda(), armarFormulario(), 0.5));

        btnBuscar.addActionListener(e -> buscar());
        txtBuscar.addActionListener(e -> buscar());      // Enter también busca
        btnRegistrar.addActionListener(e -> registrar());
        segCategoria.alCambiar(i -> tarjetasCategoria.show(panelCategoria, segCategoria.getTextoSeleccionado()));
    }

    @Override
    public void alMostrar() {
        cargarListas();
    }

    private JComponent armarBusqueda() {
        JPanel barra = new JPanel(new BorderLayout(8, 0));
        barra.setOpaque(false);
        barra.add(txtBuscar, BorderLayout.CENTER);
        barra.add(btnBuscar, BorderLayout.EAST);

        JPanel buscador = Estilos.tarjetaVertical();
        buscador.add(Estilos.campo("Documento o nombre", barra));
        buscador.add(lblResultado);

        JTable tabla = TablaHelper.tabla(modelo);
        TablaHelper.columnaChip(tabla, 2);
        TablaHelper.anchos(tabla, 26, 50, 24);

        JPanel izquierda = new JPanel(new BorderLayout(0, 14));
        izquierda.setOpaque(false);
        izquierda.add(buscador, BorderLayout.NORTH);
        izquierda.add(TablaHelper.conScroll(tabla), BorderLayout.CENTER);
        return izquierda;
    }

    private JComponent armarFormulario() {
        txtNacimiento.setToolTipText("Por ejemplo 14/03/1998");

        // Una tarjeta por categoría; el Segmentado decide cuál se ve
        panelCategoria.setOpaque(false);
        panelCategoria.add(Estilos.arriba(Estilos.rejilla(2,
                Estilos.campo("Aseguradora", cboAseguradora),
                Estilos.campo("N.º de afiliación", txtNumAfiliacion),
                Estilos.campo("Fecha de afiliación", txtFechaAfiliacion))), "Afiliado");
        panelCategoria.add(Estilos.arriba(Estilos.ayuda(
                "El particular paga la tarifa completa; no pide datos adicionales.")), "Particular");
        panelCategoria.add(Estilos.arriba(Estilos.campo("Convenio empresarial (solo vigentes)", cboConvenio)), "Convenio");

        JPanel filaCodeudor = new JPanel(new BorderLayout(8, 0));
        filaCodeudor.setOpaque(false);
        Boton btnCodeudor = Boton.secundario("Buscar");
        btnCodeudor.addActionListener(e -> buscarCodeudor());
        filaCodeudor.add(txtCodeudor, BorderLayout.CENTER);
        filaCodeudor.add(btnCodeudor, BorderLayout.EAST);

        Boton btnLimpiar = Boton.secundario("Limpiar");
        btnLimpiar.addActionListener(e -> limpiar());
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.add(btnLimpiar);
        botones.add(btnRegistrar);

        JPanel form = Estilos.tarjetaVertical();
        form.add(Estilos.subtitulo("Nuevo paciente"));
        form.add(Estilos.seccion("Identificación y contacto"));
        form.add(Estilos.rejilla(2,
                Estilos.campo("Tipo de documento", cboTipoDoc),
                Estilos.campo("Número de documento", txtDocumento),
                Estilos.campo("Primer nombre", txtPrimerNombre),
                Estilos.campo("Segundo nombre", txtSegundoNombre),
                Estilos.campo("Primer apellido", txtPrimerApellido),
                Estilos.campo("Segundo apellido", txtSegundoApellido),
                Estilos.campo("Nacimiento (DD/MM/AAAA)", txtNacimiento),
                Estilos.campo("Sexo", cboSexo),
                Estilos.campo("Teléfonos (separados por coma)", txtTelefonos),
                Estilos.campo("Correo", txtCorreo)));
        form.add(Box.createVerticalStrut(10));
        form.add(Estilos.rejilla(3,
                Estilos.campo("Calle", txtCalle),
                Estilos.campo("Barrio", txtBarrio),
                Estilos.campo("Ciudad", txtCiudad)));
        form.add(Estilos.seccion("Categoría"));
        form.add(segCategoria);
        form.add(Box.createVerticalStrut(10));
        panelCategoria.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(panelCategoria);
        form.add(Estilos.seccion("Codeudor"));
        form.add(Estilos.campo("Documento del codeudor", filaCodeudor));
        form.add(lblCodeudor);
        form.add(Box.createVerticalStrut(12));
        form.add(aviso);
        form.add(Box.createVerticalStrut(12));
        form.add(botones);

        JScrollPane scroll = Estilos.scrollVertical(form);
        return scroll;
    }

    /** Aseguradoras y convenios vigentes para los combos del formulario. */
    private void cargarListas() {
        SegundoPlano.ejecutar(this, () -> new Object[]{
                catalogos.listarActivos(Catalogo.ASEGURADORA), convenios.listarVigentes()}, datos -> {
            cboAseguradora.removeAllItems();
            cboConvenio.removeAllItems();
            @SuppressWarnings("unchecked") List<ItemCatalogo> aseguradoras = (List<ItemCatalogo>) datos[0];
            @SuppressWarnings("unchecked") List<ConvenioResumen> vigentes = (List<ConvenioResumen>) datos[1];
            aseguradoras.forEach(cboAseguradora::addItem);
            vigentes.forEach(cboConvenio::addItem);
        });
    }

    /**
     * Versión larga del patrón SwingWorker, para tenerla de ejemplo.
     * Las demás pantallas usan SegundoPlano.ejecutar(...), que hace exactamente esto.
     */
    private void buscar() {
        String texto = txtBuscar.getText().trim();
        if (texto.length() < 3) {                        // se valida antes de llamar al servicio
            lblResultado.setText("Escriba al menos 3 caracteres.");
            return;
        }
        btnBuscar.setEnabled(false);
        new SwingWorker<List<PacienteResumen>, Void>() {
            @Override
            protected List<PacienteResumen> doInBackground() throws Exception {
                return servicio.buscar(texto);           // fuera del hilo de la interfaz
            }

            @Override
            protected void done() {                      // de vuelta en el hilo de la interfaz
                btnBuscar.setEnabled(true);
                try {
                    modelo.setRowCount(0);
                    for (PacienteResumen p : get()) {
                        modelo.addRow(new Object[]{p.getDocumento(), p.getNombreCompleto(), p.getCategoria()});
                    }
                    lblResultado.setText(modelo.getRowCount() == 0
                            ? "No se encontraron pacientes."
                            : modelo.getRowCount() + " pacientes encontrados.");
                } catch (InterruptedException | ExecutionException ex) {
                    Throwable causa = ex.getCause();     // SwingWorker envuelve el error real
                    lblResultado.setText(causa instanceof SQLException sql
                            ? MensajesBD.traducir(sql) : "No se pudo buscar.");
                }
            }
        }.execute();
    }

    private void buscarCodeudor() {
        String doc = txtCodeudor.getText().trim();
        codeudor = null;
        if (doc.isEmpty()) {
            lblCodeudor.setText("Opcional. Debe ser otro paciente ya registrado.");
            return;
        }
        if (doc.equals(txtDocumento.getText().trim())) {
            lblCodeudor.setText("El codeudor no puede ser el mismo paciente.");     // HU-05 caso 5
            return;
        }
        SegundoPlano.ejecutar(this, () -> servicio.buscarPorDocumento(doc), encontrado -> {
            codeudor = encontrado.orElse(null);
            lblCodeudor.setText(codeudor == null
                    ? "No hay un paciente con ese documento."
                    : "Codeudor: " + codeudor.getNombreCompleto());
        });
    }

    private void registrar() {
        String error = validar();
        if (error != null) {
            aviso.error(error);
            return;
        }
        PacienteNuevo nuevo = leerFormulario();
        btnRegistrar.setEnabled(false);
        SegundoPlano.ejecutar(this, () -> servicio.registrar(nuevo), id -> {
            aviso.exito("Paciente registrado: " + nuevo.getPrimerNombre() + " " + nuevo.getPrimerApellido() + ".");
            limpiarCampos();
        }, () -> btnRegistrar.setEnabled(true));
    }

    /** Reglas del formulario. Devuelve el primer error o null si todo está bien. */
    private String validar() {
        if (!Validador.soloDigitos(txtDocumento.getText().trim(), 5, 15)) {
            return "El número de documento debe tener entre 5 y 15 dígitos, sin puntos.";
        }
        if (Validador.vacio(txtPrimerNombre.getText()) || Validador.vacio(txtPrimerApellido.getText())) {
            return "El primer nombre y el primer apellido son obligatorios.";
        }
        LocalDate nacimiento = Validador.fecha(txtNacimiento.getText());
        if (nacimiento == null || nacimiento.isAfter(LocalDate.now())) {
            return "Escriba una fecha de nacimiento válida (DD/MM/AAAA) que no sea futura.";
        }
        if (!Validador.vacio(txtCorreo.getText()) && !Validador.correoValido(txtCorreo.getText().trim())) {
            return "El correo no tiene un formato válido.";
        }
        switch (segCategoria.getSeleccion()) {
            case 0 -> {                                                      // afiliado (HU-05 caso 1)
                if (cboAseguradora.getSelectedItem() == null || Validador.vacio(txtNumAfiliacion.getText())) {
                    return "Un afiliado necesita aseguradora, número y fecha de afiliación.";
                }
            }
            case 2 -> {                                                      // convenio (HU-05 caso 2)
                if (cboConvenio.getSelectedItem() == null) {
                    return "Elija el convenio empresarial del paciente.";
                }
            }
            default -> { }                                                   // particular: nada extra
        }
        if (!Validador.vacio(txtCodeudor.getText()) && codeudor == null) {
            return "Busque el codeudor con el botón Buscar, o deje el campo vacío.";
        }
        return null;
    }

    private PacienteNuevo leerFormulario() {
        int categoria = segCategoria.getSeleccion();
        ItemCatalogo aseguradora = (ItemCatalogo) cboAseguradora.getSelectedItem();
        ConvenioResumen convenio = (ConvenioResumen) cboConvenio.getSelectedItem();
        List<String> telefonos = Arrays.stream(txtTelefonos.getText().split(","))
                .map(String::trim).filter(t -> !t.isEmpty()).toList();
        return new PacienteNuevo(
                (String) cboTipoDoc.getSelectedItem(), txtDocumento.getText().trim(),
                txtPrimerNombre.getText().trim(), vacioANull(txtSegundoNombre),
                txtPrimerApellido.getText().trim(), vacioANull(txtSegundoApellido),
                Validador.fecha(txtNacimiento.getText()), (String) cboSexo.getSelectedItem(), vacioANull(txtCorreo),
                vacioANull(txtCalle), vacioANull(txtBarrio), vacioANull(txtCiudad),
                telefonos,
                // CORRECCIÓN ENTREGA 1 (obs. 3): el subtipo sale del enum de la especialización, no de un texto suelto.
                // El orden del selector (Afiliado, Particular, Convenio) es el mismo de SubtipoPaciente.
                SubtipoPaciente.values()[categoria],
                categoria == 0 && aseguradora != null ? aseguradora.getId() : null,
                categoria == 0 ? txtNumAfiliacion.getText().trim() : null,
                categoria == 0 ? txtFechaAfiliacion.getFecha() : null,
                categoria == 2 && convenio != null ? convenio.getIdConvenio() : null,
                codeudor == null ? null : codeudor.getIdPersona());
    }

    private static String vacioANull(JTextField campo) {
        String t = campo.getText().trim();
        return t.isEmpty() ? null : t;
    }

    private void limpiar() {
        limpiarCampos();
        aviso.ocultar();
    }

    private void limpiarCampos() {
        for (JTextField t : new JTextField[]{txtDocumento, txtPrimerNombre, txtSegundoNombre, txtPrimerApellido,
                txtSegundoApellido, txtNacimiento, txtTelefonos, txtCorreo, txtCalle, txtBarrio,
                txtNumAfiliacion, txtCodeudor}) {
            t.setText("");
        }
        txtFechaAfiliacion.setFecha(LocalDate.now());
        txtCiudad.setText("Tuluá");
        codeudor = null;
        lblCodeudor.setText("Opcional. Debe ser otro paciente ya registrado.");
        segCategoria.setSeleccion(0);
    }
}
