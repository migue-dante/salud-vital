package vista.admin;

import modelo.Catalogo;
import vista.comun.Pantalla;
import vista.comun.Segmentado;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista de catálogos (HU-15): una pestaña por catálogo, cada una con su lista y su formulario.
 * Los eventos y la lógica están en controlador.ControladorCatalogos.
 */
public class CatalogosPanel extends Pantalla {
    private final List<PestanaCatalogo> pestanas = new ArrayList<>();
    private final String[] titulos;
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
    private final Segmentado barra;

    public CatalogosPanel() {
        super("Catálogos", "Especialidades, aseguradoras, empresas, tipos de consulta y servicios con su precio (HU-15).");
        // Pestañas como en el mockup: una barra de opciones arriba y un CardLayout con un panel por catálogo
        Catalogo[] catalogos = Catalogo.values();
        titulos = new String[catalogos.length];
        contenido.setOpaque(false);
        for (int i = 0; i < catalogos.length; i++) {
            PestanaCatalogo p = new PestanaCatalogo(catalogos[i]);
            pestanas.add(p);
            titulos[i] = catalogos[i].getTitulo();
            contenido.add(p, titulos[i]);
        }
        barra = new Segmentado(titulos);
        JPanel arriba = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));    // la barra no ocupa todo el ancho
        arriba.setOpaque(false);
        arriba.add(barra);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 16));
        cuerpo.setOpaque(false);
        cuerpo.add(arriba, BorderLayout.NORTH);
        cuerpo.add(contenido, BorderLayout.CENTER);
        setCuerpo(cuerpo);
    }

    /** Muestra la pestaña número i (en el orden de Catalogo.values()). */
    public void mostrarPestana(int i) {
        tarjetas.show(contenido, titulos[i]);
    }

    public Segmentado getBarra() {
        return barra;
    }

    public List<PestanaCatalogo> getPestanas() {
        return pestanas;
    }
}
