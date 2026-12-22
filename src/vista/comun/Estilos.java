package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;

/**
 * Colores, letras y piezas comunes de todas las pantallas.
 * Los valores salen de los mockups (lienzo "Salud Vital – Mockups"), para que el programa se vea igual.
 */
public final class Estilos {
    // Paleta de los mockups
    public static final Color AZUL = new Color(0x0B4778);           // menú lateral y títulos
    public static final Color AZUL_MEDIO = new Color(0x0E5A94);     // tarjeta del perfil, hover del menú
    public static final Color TURQUESA = new Color(0x078F92);       // detalles y foco
    public static final Color VERDE = new Color(0x067F82);          // botón principal y opción activa
    public static final Color TURQUESA_TEXTO = new Color(0x066E71); // rótulos de sección
    public static final Color FONDO = new Color(0xF4F6F8);          // fondo de las pantallas
    public static final Color BLANCO = Color.WHITE;
    public static final Color TEXTO = new Color(0x1E2A33);
    public static final Color TEXTO_SUAVE = new Color(0x5B6B78);
    public static final Color BORDE = new Color(0xDCE2E8);          // borde de tarjetas
    public static final Color BORDE_CAMPO = new Color(0xAEB9C3);
    public static final Color SELECCION = new Color(0xE2F3F3);      // fila elegida
    public static final Color CABECERA_TABLA = new Color(0xE9EEF3);
    public static final Color MENU_TEXTO = new Color(0xE8F0F7);
    public static final Color MENU_SUAVE = new Color(0x9FC3E0);
    public static final Color ROJO = new Color(0xA8261D);

    private Estilos() { }

    /** Se llama una vez en Main, ANTES de poner el look and feel Nimbus, para teñirlo con la paleta. */
    public static void instalar() {
        UIManager.put("control", FONDO);                         // fondo de todos los paneles
        UIManager.put("nimbusBase", new Color(0x46637A));        // barras, flechas y casillas: azul grisáceo
        UIManager.put("nimbusBlueGrey", new Color(0xC9D3DC));    // combos y botones de Nimbus: gris claro
        UIManager.put("nimbusBorder", BORDE_CAMPO);              // borde de los campos
        UIManager.put("nimbusFocus", TURQUESA);                  // borde del campo con el foco
        UIManager.put("nimbusSelectionBackground", VERDE);       // selección en listas y combos
        UIManager.put("nimbusLightBackground", BLANCO);          // fondo de campos y tablas
        UIManager.put("text", TEXTO);
        UIManager.put("defaultFont", new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        UIManager.put("Table.alternateRowColor", BLANCO);        // sin filas rayadas, como el mockup
    }

    /** Título grande de una pantalla. */
    public static JLabel titulo(String texto) {
        return etiqueta(texto, Font.BOLD, 22f, AZUL);
    }

    /** Título de una tarjeta o sección ("Agendar cita", "Citas del día"). */
    public static JLabel subtitulo(String texto) {
        return etiqueta(texto, Font.BOLD, 16f, AZUL);
    }

    /** Rótulo pequeño en mayúsculas ("DATOS DEL CONVENIO"). */
    public static JLabel seccion(String texto) {
        JLabel l = etiqueta(texto.toUpperCase(), Font.BOLD, 11f, TURQUESA_TEXTO);
        l.setBorder(BorderFactory.createEmptyBorder(14, 0, 6, 0));
        return l;
    }

    /** Texto gris de ayuda debajo de un formulario o una tabla. */
    public static JLabel ayuda(String texto) {
        JLabel l = etiqueta("<html>" + texto + "</html>", Font.PLAIN, 12f, TEXTO_SUAVE);
        l.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        return l;
    }

    public static JLabel etiqueta(String texto, int estilo, float tamano, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(l.getFont().deriveFont(estilo, tamano));
        l.setForeground(color);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    /** Borde de tarjeta: línea gris clara y espacio por dentro. */
    public static Border bordeTarjeta(int relleno) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE, 1, true),
                BorderFactory.createEmptyBorder(relleno, relleno, relleno, relleno));
    }

    /** Tarjeta blanca con borde, como las "card" de los mockups. */
    public static JPanel tarjeta(JComponent contenido) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BLANCO);
        p.setBorder(bordeTarjeta(16));
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    /** Tarjeta vacía con BoxLayout vertical, para ir agregando filas. */
    public static JPanel tarjetaVertical() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(BLANCO);
        p.setBorder(bordeTarjeta(18));
        return p;
    }

    /** Un campo con su etiqueta encima, como en los mockups. */
    public static JPanel campo(String etiqueta, JComponent componente) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = etiqueta(etiqueta, Font.BOLD, 12f, new Color(0x33414D));
        l.setLabelFor(componente);
        p.add(l, BorderLayout.NORTH);
        p.add(componente, BorderLayout.CENTER);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    /** Rejilla de campos en n columnas (por ejemplo, 2 columnas para un formulario). */
    public static JPanel rejilla(int columnas, JComponent... campos) {
        JPanel p = new JPanel(new GridLayout(0, columnas, 14, 10));
        p.setOpaque(false);
        for (JComponent c : campos) {
            p.add(c);
        }
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    /**
     * Dos columnas lado a lado. pesoIzquierda (entre 0 y 1) es la parte del ancho para la izquierda,
     * siempre la misma sin importar el contenido (como los porcentajes del mockup).
     */
    public static JPanel dosColumnas(JComponent izquierda, JComponent derecha, double pesoIzquierda) {
        final int espacio = 24;
        JPanel p = new JPanel(null) {
            @Override
            public void doLayout() {
                int ancho = getWidth() - espacio;
                int anchoIzq = (int) Math.round(ancho * pesoIzquierda);
                izquierda.setBounds(0, 0, anchoIzq, getHeight());
                derecha.setBounds(anchoIzq + espacio, 0, ancho - anchoIzq, getHeight());
            }

            @Override
            public Dimension getPreferredSize() {
                Dimension a = izquierda.getPreferredSize();
                Dimension b = derecha.getPreferredSize();
                return new Dimension(a.width + b.width + espacio, Math.max(a.height, b.height));
            }
        };
        p.setOpaque(false);
        p.add(izquierda);
        p.add(derecha);
        return p;
    }

    /**
     * Pone un formulario largo dentro de un JScrollPane que solo se desplaza hacia abajo:
     * el contenido siempre toma el ancho disponible (nunca aparece barra horizontal).
     */
    public static JScrollPane scrollVertical(JComponent contenido) {
        class Ajustado extends JPanel implements Scrollable {
            Ajustado() {
                super(new BorderLayout());
                setOpaque(false);
                add(contenido, BorderLayout.NORTH);
            }

            @Override
            public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

            @Override
            public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }

            @Override
            public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height - 32; }

            @Override
            public boolean getScrollableTracksViewportWidth() { return true; }     // sin barra horizontal

            @Override
            public boolean getScrollableTracksViewportHeight() { return false; }
        }
        JScrollPane scroll = new JScrollPane(new Ajustado(),
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sinBordes(scroll);
        BarraDelgada.aplicar(scroll);
        return scroll;
    }

    /** Deja el componente arriba con su alto natural (CardLayout y GridLayout estiran lo que tienen dentro). */
    public static JPanel arriba(JComponent contenido) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(contenido, BorderLayout.NORTH);
        return p;
    }

    /** Quita los bordes que Nimbus le pone a un JScrollPane y deja ver el fondo. */
    public static void sinBordes(JScrollPane scroll) {
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setViewportBorder(BorderFactory.createEmptyBorder());   // Nimbus dibuja una línea aquí
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
    }

    /** Colores [fondo, texto] de una "chip" según su texto (categoría o estado). */
    public static Color[] coloresChip(String texto) {
        String t = texto == null ? "" : texto.toLowerCase();
        switch (t) {
            case "afiliado":
            case "programada":
            case "recepcionista":
            case "por iniciar":
                return new Color[]{new Color(0xE3EEF7), AZUL};
            case "convenio":
            case "finalizada":
            case "atendido":
            case "activo":
            case "vigente":
            case "pagada":
                return new Color[]{new Color(0xDDF1F1), new Color(0x05595C)};
            case "en curso":
            case "en espera":
            case "director":
            case "pendiente":
                return new Color[]{new Color(0xFFF1D6), new Color(0x7A4A00)};
            case "cancelada":
            case "cancelado":
            case "vencido":
            case "no asistio":
            case "no asistió":
                return new Color[]{new Color(0xFBE4E2), new Color(0x8C1D18)};
            case "administrador":
                return new Color[]{new Color(0xEDE7F6), new Color(0x4A2C80)};
            default:
                return new Color[]{new Color(0xEEF1F4), new Color(0x44515C)}; // particular, inactivo...
        }
    }
}
