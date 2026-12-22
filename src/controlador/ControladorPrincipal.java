package controlador;

import modelo.FranjaLibre;
import modelo.ItemCatalogo;
import seguridad.Sesion;
import servicio.AtencionService;
import servicio.CatalogoService;
import servicio.CitaService;
import servicio.ConvenioService;
import servicio.CostoService;
import servicio.FacturaService;
import servicio.MedicoService;
import servicio.PacienteService;
import servicio.ReporteService;
import servicio.TurnoService;
import servicio.UsuarioService;
import vista.LoginFrame;
import vista.MainFrame;
import vista.admin.CatalogosPanel;
import vista.admin.ConveniosPanel;
import vista.admin.MedicosPanel;
import vista.admin.TarifasPanel;
import vista.admin.UsuariosPanel;
import vista.comun.Boton;
import vista.comun.Pantalla;
import vista.direccion.ReportesPanel;
import vista.recepcion.AtencionPanel;
import vista.recepcion.CitasPanel;
import vista.recepcion.CostosPanel;
import vista.recepcion.DisponibilidadPanel;
import vista.recepcion.PacientesPanel;
import vista.recepcion.TurnosPanel;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controlador de la ventana principal: arma el menú con solo las pantallas del perfil (HU-01 casos 3 y 4),
 * crea la vista y el controlador de cada pantalla, cambia de pantalla y cierra la sesión.
 */
public class ControladorPrincipal implements ActionListener {
    public static final String PACIENTES = "Pacientes";
    public static final String DISPONIBILIDAD = "Disponibilidad";
    public static final String COSTOS = "Costos";
    public static final String CITAS = "Citas";
    public static final String TURNOS = "Turnos";
    public static final String ATENCION = "Atención y caja";
    public static final String MEDICOS = "Médicos";
    public static final String CATALOGOS = "Catálogos";
    public static final String TARIFAS = "Tarifas";
    public static final String CONVENIOS = "Convenios";
    public static final String USUARIOS = "Usuarios";
    public static final String REPORTES = "Reportes";

    private final MainFrame vista;
    private final Map<String, ControladorPantalla> controladores = new LinkedHashMap<>();
    private ControladorCitas citas;            // Disponibilidad le pasa aquí la franja elegida

    // Modelo: un objeto de cada servicio, compartido por todas las pantallas
    private final CatalogoService catalogos = new CatalogoService();
    private final ConvenioService convenios = new ConvenioService();
    private final PacienteService pacientes = new PacienteService();
    private final MedicoService medicos = new MedicoService();
    private final CostoService costos = new CostoService();

    public ControladorPrincipal(MainFrame vista) {
        this.vista = vista;
        switch (Sesion.getRol()) {
            case RECEPCIONISTA:
                armarRecepcion();
                break;
            case ADMINISTRADOR:
                armarAdministracion();
                break;
            case DIRECTOR:
                ReportesPanel vReportes = new ReportesPanel();
                agregar(REPORTES, vReportes, new ControladorReportes(vReportes, new ReporteService(), catalogos));
                break;
            default:
                break;
        }
        this.vista.terminarMenu();
        for (Boton boton : this.vista.getBotonesMenu().values()) {
            boton.addActionListener(this);                    // el controlador escucha cada opción del menú
        }
        this.vista.getBtnSalir().addActionListener(this);
    }

    private void armarRecepcion() {
        PacientesPanel vPacientes = new PacientesPanel();
        agregar(PACIENTES, vPacientes, new ControladorPacientes(vPacientes, pacientes, catalogos, convenios));

        DisponibilidadPanel vDisponibilidad = new DisponibilidadPanel();
        agregar(DISPONIBILIDAD, vDisponibilidad, new ControladorDisponibilidad(vDisponibilidad, medicos, catalogos, this));

        CostosPanel vCostos = new CostosPanel();
        agregar(COSTOS, vCostos, new ControladorCostos(vCostos, costos, catalogos, convenios, pacientes, this));

        CitasPanel vCitas = new CitasPanel();
        citas = new ControladorCitas(vCitas, new CitaService(), medicos, catalogos, costos, pacientes);
        agregar(CITAS, vCitas, citas);

        TurnosPanel vTurnos = new TurnosPanel();
        agregar(TURNOS, vTurnos, new ControladorTurnos(vTurnos, new TurnoService(), catalogos, pacientes, this));

        AtencionPanel vAtencion = new AtencionPanel();
        agregar(ATENCION, vAtencion, new ControladorAtencion(vAtencion, new AtencionService(), catalogos, costos,
                new FacturaService(), pacientes));
    }

    private void armarAdministracion() {
        MedicosPanel vMedicos = new MedicosPanel();
        agregar(MEDICOS, vMedicos, new ControladorMedicos(vMedicos, medicos, catalogos));

        CatalogosPanel vCatalogos = new CatalogosPanel();
        agregar(CATALOGOS, vCatalogos, new ControladorCatalogos(vCatalogos, catalogos));

        TarifasPanel vTarifas = new TarifasPanel();
        agregar(TARIFAS, vTarifas, new ControladorTarifas(vTarifas, catalogos));

        ConveniosPanel vConvenios = new ConveniosPanel();
        agregar(CONVENIOS, vConvenios, new ControladorConvenios(vConvenios, convenios, catalogos));

        UsuariosPanel vUsuarios = new UsuariosPanel();
        agregar(USUARIOS, vUsuarios, new ControladorUsuarios(vUsuarios, new UsuarioService()));
    }

    /** Pone la pantalla en la ventana (con su botón en el menú) y guarda su controlador. */
    private void agregar(String nombre, Pantalla pantalla, ControladorPantalla controlador) {
        vista.agregarPantalla(nombre, pantalla);
        controladores.put(nombre, controlador);
    }

    /** Abre la primera opción del perfil y muestra la ventana. */
    public void iniciar() {
        for (String primera : controladores.keySet()) {
            mostrar(primera);
            break;
        }
        vista.setVisible(true);
    }

    /** Cambia de pantalla y le pide a su controlador que recargue los datos. */
    public void mostrar(String nombre) {
        vista.mostrar(nombre);
        controladores.get(nombre).alMostrar();
    }

    /** "Agendar cita en esta franja" en Disponibilidad: la franja pasa a Citas. */
    public void irACitas(ItemCatalogo especialidad, FranjaLibre franja) {
        citas.prellenar(especialidad, franja);
        mostrar(CITAS);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnSalir()) {
            cerrarSesion();
            return;
        }
        for (Map.Entry<String, Boton> opcion : vista.getBotonesMenu().entrySet()) {
            if (e.getSource() == opcion.getValue()) {
                mostrar(opcion.getKey());
            }
        }
    }

    private void cerrarSesion() {
        Sesion.cerrar();
        vista.dispose();
        new ControladorLogin(new LoginFrame(), new UsuarioService()).iniciar();
    }
}
