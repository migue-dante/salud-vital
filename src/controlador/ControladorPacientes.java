package controlador;

import modelo.Catalogo;
import modelo.ConvenioResumen;
import modelo.ItemCatalogo;
import modelo.PacienteNuevo;
import modelo.PacienteResumen;
import modelo.SubtipoPaciente;
import servicio.CatalogoService;
import servicio.ConvenioService;
import servicio.PacienteService;
import util.Formato;
import util.Validador;
import vista.comun.MensajeError;
import vista.comun.TablaHelper;
import vista.recepcion.PacientesPanel;

import javax.swing.JTextField;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Controlador de pacientes (HU-05): buscar, registrar y editar. */
public class ControladorPacientes implements ControladorPantalla, ActionListener, ListSelectionListener {
    private final PacientesPanel vista;
    private final PacienteService modelo;
    private final CatalogoService catalogos;
    private final ConvenioService convenios;
    private List<PacienteResumen> encontrados = new ArrayList<>();   // misma posición que las filas de la tabla
    private PacienteResumen codeudor;
    private int idActual = 0;                                        // 0 = paciente nuevo

    public ControladorPacientes(PacientesPanel vista, PacienteService modelo, CatalogoService catalogos,
                                ConvenioService convenios) {
        this.vista = vista;
        this.modelo = modelo;
        this.catalogos = catalogos;
        this.convenios = convenios;
        this.vista.getBtnBuscar().addActionListener(this);
        this.vista.getTxtBuscar().addActionListener(this);          // Enter también busca
        this.vista.getTabla().getSelectionModel().addListSelectionListener(this);
        this.vista.getSegCategoria().addActionListener(this);
        this.vista.getBtnCodeudor().addActionListener(this);
        this.vista.getBtnLimpiar().addActionListener(this);
        this.vista.getBtnRegistrar().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        ItemCatalogo aseguradora = (ItemCatalogo) vista.getCboAseguradora().getSelectedItem();
        ConvenioResumen convenio = (ConvenioResumen) vista.getCboConvenio().getSelectedItem();
        cargarListas();                                  // al volver a la pantalla se conserva lo que estaba elegido
        if (aseguradora != null) {
            elegirAseguradora(aseguradora.getId());
        }
        if (convenio != null) {
            elegirConvenio(convenio.getIdConvenio());
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object fuente = e.getSource();
        if (fuente == vista.getBtnBuscar() || fuente == vista.getTxtBuscar()) {
            buscar();
        } else if (vista.getSegCategoria().contiene(fuente)) {
            vista.mostrarCategoria(vista.getSegCategoria().getTextoSeleccionado());
        } else if (fuente == vista.getBtnCodeudor()) {
            buscarCodeudor();
        } else if (fuente == vista.getBtnLimpiar()) {
            limpiar();
            vista.getAviso().ocultar();
        } else if (fuente == vista.getBtnRegistrar()) {
            guardar();
        }
    }

    @Override
    public void valueChanged(ListSelectionEvent e) {
        if (!e.getValueIsAdjusting()) {
            abrirElegido();
        }
    }

    /** Aseguradoras y convenios vigentes para los combos del formulario. */
    private void cargarListas() {
        List<ItemCatalogo> aseguradoras;
        List<ConvenioResumen> vigentes;
        try {
            aseguradoras = catalogos.listarActivos(Catalogo.ASEGURADORA);
            vigentes = convenios.listarVigentes();
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        vista.getCboAseguradora().removeAllItems();
        vista.getCboConvenio().removeAllItems();
        for (ItemCatalogo a : aseguradoras) {
            vista.getCboAseguradora().addItem(a);
        }
        for (ConvenioResumen c : vigentes) {
            vista.getCboConvenio().addItem(c);
        }
    }

    /** Deja elegida esa aseguradora. Si ya no está activa se agrega, para no cambiársela a quien la tiene. */
    private void elegirAseguradora(int id) {
        for (int i = 0; i < vista.getCboAseguradora().getItemCount(); i++) {
            if (vista.getCboAseguradora().getItemAt(i).getId() == id) {
                vista.getCboAseguradora().setSelectedIndex(i);
                return;
            }
        }
        if (idActual == 0) {
            return;                                      // un paciente nuevo solo puede elegir las activas
        }
        try {
            for (ItemCatalogo a : catalogos.listar(Catalogo.ASEGURADORA)) {
                if (a.getId() == id) {
                    vista.getCboAseguradora().addItem(a);
                    vista.getCboAseguradora().setSelectedItem(a);
                }
            }
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
        }
    }

    /** Igual con el convenio: el del paciente se muestra aunque ya haya vencido. */
    private void elegirConvenio(int id) {
        for (int i = 0; i < vista.getCboConvenio().getItemCount(); i++) {
            if (vista.getCboConvenio().getItemAt(i).getIdConvenio() == id) {
                vista.getCboConvenio().setSelectedIndex(i);
                return;
            }
        }
        if (idActual == 0) {
            return;
        }
        try {
            for (ConvenioResumen c : convenios.listar()) {
                if (c.getIdConvenio() == id) {
                    vista.getCboConvenio().addItem(c);
                    vista.getCboConvenio().setSelectedItem(c);
                }
            }
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
        }
    }

    private void buscar() {
        String texto = vista.getTxtBuscar().getText().trim();
        if (texto.length() < 3) {                        // se valida antes de llamar al servicio
            vista.setResultado("Escriba al menos 3 caracteres.");
            return;
        }
        List<PacienteResumen> lista;
        try {
            lista = modelo.buscar(texto);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            vista.setResultado("No se pudo buscar.");
            return;
        }
        TablaHelper.quitarSeleccion(vista.getTabla());   // antes de cambiar las filas
        vista.getModelo().setRowCount(0);
        encontrados = lista;
        for (PacienteResumen p : encontrados) {
            vista.getModelo().addRow(new Object[]{p.getDocumento(), p.getNombreCompleto(), p.getCategoria()});
        }
        if (encontrados.isEmpty()) {
            vista.setResultado("No se encontraron pacientes.");
        } else {
            vista.setResultado(encontrados.size() == 1 ? "1 paciente encontrado." : encontrados.size() + " pacientes encontrados.");
        }
    }

    /** Trae los datos del paciente elegido en la lista y los pone en el formulario para editarlos. */
    private void abrirElegido() {
        int fila = TablaHelper.filaModelo(vista.getTabla());
        if (fila < 0) {
            return;
        }
        PacienteResumen elegido = encontrados.get(fila);
        PacienteNuevo p;
        PacienteResumen responsable = null;
        try {
            p = modelo.cargar(elegido.getIdPersona());
            if (p != null && p.getIdCodeudor() != null) {
                responsable = modelo.buscarPorId(p.getIdCodeudor());
            }
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (p == null) {
            return;
        }
        idActual = elegido.getIdPersona();
        codeudor = responsable;
        cargarListas();
        vista.mostrarEdicion(elegido.getNombreCompleto());
        vista.getCboTipoDoc().setSelectedItem(p.getTipoDocumento());
        vista.getTxtDocumento().setText(p.getNumDocumento());
        vista.getTxtPrimerNombre().setText(p.getPrimerNombre());
        vista.getTxtSegundoNombre().setText(p.getSegundoNombre());        // setText(null) deja el campo vacío
        vista.getTxtPrimerApellido().setText(p.getPrimerApellido());
        vista.getTxtSegundoApellido().setText(p.getSegundoApellido());
        vista.getTxtNacimiento().setText(Formato.fecha(p.getFechaNacimiento()));
        if (p.getSexo() == null) {
            vista.getCboSexo().setSelectedIndex(-1);
        } else {
            vista.getCboSexo().setSelectedItem(p.getSexo().equals("F") ? "Femenino" : "Masculino");
        }
        vista.getTxtTelefonos().setText(String.join(", ", p.getTelefonos()));
        vista.getTxtCorreo().setText(p.getEmail());
        vista.getTxtCalle().setText(p.getCalle());
        vista.getTxtBarrio().setText(p.getBarrio());
        vista.getTxtCiudad().setText(p.getCiudad());
        vista.getSegCategoria().setSeleccion(p.getCategoria().ordinal());
        vista.mostrarCategoria(vista.getSegCategoria().getTextoSeleccionado());
        vista.getTxtNumAfiliacion().setText(p.getNumAfiliacion());
        vista.getTxtFechaAfiliacion().setFecha(p.getFechaAfiliacion() == null ? LocalDate.now() : p.getFechaAfiliacion());
        if (p.getIdAseguradora() != null) {
            elegirAseguradora(p.getIdAseguradora());
        }
        if (p.getIdConvenio() != null) {
            elegirConvenio(p.getIdConvenio());
        }
        if (codeudor == null) {
            vista.getTxtCodeudor().setText("");
            vista.setCodeudor(PacientesPanel.AYUDA_CODEUDOR);
        } else {
            vista.getTxtCodeudor().setText(codeudor.getDocumento());
            vista.setCodeudor("Codeudor: " + codeudor.getNombreCompleto());
        }
        vista.getAviso().ocultar();
    }

    private void buscarCodeudor() {
        String doc = vista.getTxtCodeudor().getText().trim();
        codeudor = null;
        if (doc.isEmpty()) {
            vista.setCodeudor(PacientesPanel.AYUDA_CODEUDOR);
            return;
        }
        if (doc.equals(vista.getTxtDocumento().getText().trim())) {
            vista.setCodeudor("El codeudor no puede ser el mismo paciente.");     // HU-05 caso 5
            return;
        }
        try {
            codeudor = modelo.buscarPorDocumento(doc);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (codeudor == null) {
            vista.setCodeudor("No hay un paciente con ese documento.");
        } else {
            vista.getAviso().ocultar();
            vista.setCodeudor("Codeudor: " + codeudor.getNombreCompleto());
        }
    }

    /** Registra el paciente nuevo o guarda los cambios del que se abrió. */
    private void guardar() {
        String error = validar();
        if (error != null) {
            vista.getAviso().error(error);
            return;
        }
        PacienteNuevo datos = leerFormulario();
        boolean esNuevo = idActual == 0;
        try {
            if (esNuevo) {
                modelo.registrar(datos);
            } else {
                modelo.actualizar(idActual, datos);
            }
        } catch (SQLException | IllegalArgumentException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        if (!esNuevo) {
            buscar();                                    // la lista muestra el nombre y la categoría nuevos
        }
        limpiar();
        vista.getAviso().exito((esNuevo ? "Paciente registrado: " : "Paciente actualizado: ")
                + datos.getPrimerNombre() + " " + datos.getPrimerApellido() + ".");
    }

    /** Reglas del formulario. Devuelve el primer error o null si todo está bien. */
    private String validar() {
        if (!Validador.soloDigitos(vista.getTxtDocumento().getText().trim(), 5, 15)) {
            return "El número de documento debe tener entre 5 y 15 dígitos, sin puntos.";
        }
        if (Validador.vacio(vista.getTxtPrimerNombre().getText()) || Validador.vacio(vista.getTxtPrimerApellido().getText())) {
            return "El primer nombre y el primer apellido son obligatorios.";
        }
        LocalDate nacimiento = Validador.fecha(vista.getTxtNacimiento().getText());
        if (nacimiento == null || nacimiento.isAfter(LocalDate.now())) {
            return "Escriba una fecha de nacimiento válida (DD/MM/AAAA) que no sea futura.";
        }
        String correo = vista.getTxtCorreo().getText();
        if (!Validador.vacio(correo) && !Validador.correoValido(correo.trim())) {
            return "El correo no tiene un formato válido.";
        }
        switch (vista.getSegCategoria().getSeleccion()) {
            case 0:                                   // afiliado (HU-05 caso 1)
                if (vista.getCboAseguradora().getSelectedItem() == null
                        || Validador.vacio(vista.getTxtNumAfiliacion().getText())) {
                    return "Un afiliado necesita aseguradora, número y fecha de afiliación.";
                }
                break;
            case 2:                                   // convenio (HU-05 caso 2)
                if (vista.getCboConvenio().getSelectedItem() == null) {
                    return "Elija el convenio empresarial del paciente.";
                }
                break;
            default:
                break;
        }
        String docCodeudor = vista.getTxtCodeudor().getText().trim();
        if (docCodeudor.isEmpty()) {
            codeudor = null;                          // borró el campo: queda sin codeudor
        } else if (codeudor == null || !codeudor.getDocumento().equals(docCodeudor)) {
            return "Busque el codeudor con el botón Buscar, o deje el campo vacío.";
        }
        return null;
    }

    private PacienteNuevo leerFormulario() {
        int categoria = vista.getSegCategoria().getSeleccion();
        ItemCatalogo aseguradora = (ItemCatalogo) vista.getCboAseguradora().getSelectedItem();
        ConvenioResumen convenio = (ConvenioResumen) vista.getCboConvenio().getSelectedItem();
        List<String> telefonos = new ArrayList<>();
        for (String t : vista.getTxtTelefonos().getText().split(",")) {
            if (!t.trim().isEmpty() && !telefonos.contains(t.trim())) {
                telefonos.add(t.trim());
            }
        }
        Integer idAseguradora = null;
        String numAfiliacion = null;
        LocalDate fechaAfiliacion = null;
        Integer idConvenio = null;
        if (categoria == 0 && aseguradora != null) {
            idAseguradora = aseguradora.getId();
        }
        if (categoria == 0) {
            numAfiliacion = vista.getTxtNumAfiliacion().getText().trim();
            fechaAfiliacion = vista.getTxtFechaAfiliacion().getFecha();
        }
        if (categoria == 2 && convenio != null) {
            idConvenio = convenio.getIdConvenio();
        }
        Integer idCodeudor = null;
        if (codeudor != null) {
            idCodeudor = codeudor.getIdPersona();
        }
        return new PacienteNuevo(
                (String) vista.getCboTipoDoc().getSelectedItem(), vista.getTxtDocumento().getText().trim(),
                vista.getTxtPrimerNombre().getText().trim(), vacioANull(vista.getTxtSegundoNombre()),
                vista.getTxtPrimerApellido().getText().trim(), vacioANull(vista.getTxtSegundoApellido()),
                Validador.fecha(vista.getTxtNacimiento().getText()), (String) vista.getCboSexo().getSelectedItem(),
                vacioANull(vista.getTxtCorreo()),
                vacioANull(vista.getTxtCalle()), vacioANull(vista.getTxtBarrio()), vacioANull(vista.getTxtCiudad()),
                telefonos,
                // CORRECCIÓN ENTREGA 1 (obs. 3): el subtipo sale del enum de la especialización, no de un texto suelto.
                // El orden del selector (Afiliado, Particular, Convenio) es el mismo de SubtipoPaciente.
                SubtipoPaciente.values()[categoria],
                idAseguradora, numAfiliacion, fechaAfiliacion, idConvenio, idCodeudor);
    }

    private static String vacioANull(JTextField campo) {
        String t = campo.getText().trim();
        return t.isEmpty() ? null : t;
    }

    private void limpiar() {
        idActual = 0;
        codeudor = null;
        vista.limpiarCampos();
        cargarListas();
    }
}
