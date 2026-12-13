package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/**
 * Base de todas las pantallas del menú: título, subtítulo y el cuerpo debajo.
 * Cada pantalla hace super("Título", "Qué se hace aquí") y luego setCuerpo(...).
 */
public class Pantalla extends JPanel {

    public Pantalla(String titulo, String subtitulo) {
        super(new BorderLayout(0, 18));
        setBackground(Estilos.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 24, 28));

        JPanel encabezado = new JPanel();
        encabezado.setOpaque(false);
        encabezado.setLayout(new BoxLayout(encabezado, BoxLayout.Y_AXIS));
        encabezado.add(Estilos.titulo(titulo));
        encabezado.add(Estilos.etiqueta(subtitulo, java.awt.Font.PLAIN, 13f, Estilos.TEXTO_SUAVE));
        add(encabezado, BorderLayout.NORTH);
    }

    protected void setCuerpo(JComponent cuerpo) {
        add(cuerpo, BorderLayout.CENTER);
    }

    /** Se llama cada vez que el usuario abre la pantalla desde el menú (para recargar datos). */
    public void alMostrar() {
    }
}
