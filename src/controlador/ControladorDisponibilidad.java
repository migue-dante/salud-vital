package controlador;

import modelo.Catalogo;
import modelo.FranjaLibre;
import modelo.ItemCatalogo;
import servicio.CatalogoService;
import servicio.MedicoService;
import util.Formato;
import vista.comun.BotonHora;
import vista.comun.MensajeError;
import vista.recepcion.DisponibilidadPanel;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Controlador de disponibilidad de médicos (HU-02). */
public class ControladorDisponibilidad implements ControladorPantalla, ActionListener {
    private final DisponibilidadPanel vista;
    private final MedicoService medicos;
    private final CatalogoService catalogos;
    private final ControladorPrincipal principal;      // para pasar la franja elegida a Citas

    private final List<BotonHora> botonesHora = new ArrayList<>();
    private final List<FranjaLibre> franjasDeBotones = new ArrayList<>();   // misma posición que botonesHora
    private ItemCatalogo especialidadConsultada;
    private FranjaLibre elegida;

    public ControladorDisponibilidad(DisponibilidadPanel vista, MedicoService medicos, CatalogoService catalogos,
                                     ControladorPrincipal principal) {
        this.vista = vista;
        this.medicos = medicos;
        this.catalogos = catalogos;
        this.principal = principal;
        this.vista.getBtnConsultar().addActionListener(this);
        this.vista.getBtnAgendar().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        if (vista.getCboEspecialidad().getItemCount() > 0) {
            return;                                             // las especialidades se cargan una sola vez
        }
        List<ItemCatalogo> especialidades;
        try {
            especialidades = catalogos.listarActivos(Catalogo.ESPECIALIDAD);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        for (ItemCatalogo e : especialidades) {
            vista.getCboEspecialidad().addItem(e);
        }
        consultar();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == vista.getBtnConsultar()) {
            consultar();
        } else if (e.getSource() == vista.getBtnAgendar()) {
            principal.irACitas(especialidadConsultada, elegida);
        } else {
            int i = botonesHora.indexOf(e.getSource());          // ¿fue un botón de hora?
            if (i >= 0) {
                elegir(franjasDeBotones.get(i));
            }
        }
    }

    private void consultar() {
        ItemCatalogo especialidad = (ItemCatalogo) vista.getCboEspecialidad().getSelectedItem();
        LocalDate fecha = vista.getTxtFecha().getFecha();
        if (especialidad == null) {
            vista.setResumen("Elija una especialidad.");
            return;
        }
        List<FranjaLibre> franjas;
        try {
            franjas = medicos.disponibles(especialidad.getId(), fecha);
        } catch (SQLException ex) {
            MensajeError.mostrar(vista, ex);
            return;
        }
        especialidadConsultada = especialidad;
        mostrar(franjas, especialidad.getNombre(), fecha);
    }

    /** Agrupa las franjas por médico y pinta una tarjeta por cada uno. */
    private void mostrar(List<FranjaLibre> franjas, String especialidad, LocalDate fecha) {
        elegida = null;
        botonesHora.clear();
        franjasDeBotones.clear();
        if (franjas.isEmpty()) {                                        // HU-02 caso 2
            vista.limpiarResultados("Sin médicos disponibles · " + Formato.fecha(fecha));
            vista.agregarSinMedicos(especialidad);
            vista.terminarResultados();
            return;
        }
        List<List<FranjaLibre>> porMedico = agruparPorMedico(franjas);
        String cuantos = porMedico.size() == 1 ? "1 médico" : porMedico.size() + " médicos";
        vista.limpiarResultados(cuantos + " con espacio · " + Formato.fecha(fecha));
        for (List<FranjaLibre> delMedico : porMedico) {
            List<String> horas = new ArrayList<>();
            for (FranjaLibre f : delMedico) {
                horas.add(Formato.hora(f.getHora()));
            }
            List<BotonHora> botones = vista.agregarMedico(delMedico.get(0).getMedico(), horas);
            for (int i = 0; i < botones.size(); i++) {
                botones.get(i).addActionListener(this);
                botonesHora.add(botones.get(i));
                franjasDeBotones.add(delMedico.get(i));
            }
        }
        vista.terminarResultados();
    }

    /** Junta en una lista las franjas de cada médico, en el orden en que aparece cada médico. */
    private List<List<FranjaLibre>> agruparPorMedico(List<FranjaLibre> franjas) {
        List<List<FranjaLibre>> grupos = new ArrayList<>();
        for (FranjaLibre f : franjas) {
            List<FranjaLibre> grupo = null;
            for (List<FranjaLibre> g : grupos) {
                if (g.get(0).getIdMedico() == f.getIdMedico()) {
                    grupo = g;
                }
            }
            if (grupo == null) {
                grupo = new ArrayList<>();
                grupos.add(grupo);
            }
            grupo.add(f);
        }
        return grupos;
    }

    private void elegir(FranjaLibre f) {
        elegida = f;
        vista.mostrarFranja(f.getMedico(), Formato.fecha(f.getFecha()), Formato.hora(f.getHora()));
    }
}
