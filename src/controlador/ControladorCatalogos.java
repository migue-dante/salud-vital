package controlador;

import servicio.CatalogoService;
import vista.admin.CatalogosPanel;
import vista.admin.PestanaCatalogo;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

/** Controlador de catálogos (HU-15): cambia de pestaña y tiene un controlador por cada pestaña. */
public class ControladorCatalogos implements ControladorPantalla, ActionListener {
    private final CatalogosPanel vista;
    private final List<ControladorPestanaCatalogo> pestanas = new ArrayList<>();

    public ControladorCatalogos(CatalogosPanel vista, CatalogoService modelo) {
        this.vista = vista;
        for (PestanaCatalogo p : vista.getPestanas()) {
            pestanas.add(new ControladorPestanaCatalogo(p, modelo));
        }
        this.vista.getBarra().addActionListener(this);
    }

    @Override
    public void alMostrar() {
        for (ControladorPestanaCatalogo p : pestanas) {
            p.cargar();
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (vista.getBarra().contiene(e.getSource())) {
            int i = vista.getBarra().getSeleccion();
            vista.mostrarPestana(i);
            pestanas.get(i).cargar();
        }
    }
}
