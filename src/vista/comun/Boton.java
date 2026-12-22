package vista.comun;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Botón plano con los colores de los mockups. Nimbus no deja cambiar bien el color de un JButton,
 * así que este botón pinta su propio fondo redondeado y luego deja que Swing pinte el texto.
 */
public class Boton extends JButton {

    public enum Tipo {
        PRIMARIO,    // verde: la acción principal de la pantalla (Guardar, Agendar)
        SECUNDARIO,  // blanco con borde: acciones de apoyo (Limpiar, Nuevo)
        OSCURO,      // azul: buscar y consultar
        PELIGRO,     // rojo: cancelar una cita, desactivar
        MENU         // opción del menú lateral
    }

    private final Tipo tipo;
    private boolean activo;          // solo para MENU: la pantalla que se está viendo

    public Boton(String texto, Tipo tipo) {
        super(texto);
        this.tipo = tipo;
        setContentAreaFilled(false);  // así Nimbus no pinta su degradado
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(getFont().deriveFont(tipo == Tipo.MENU ? Font.PLAIN : Font.BOLD, 13f));
        setBorder(tipo == Tipo.MENU
                ? BorderFactory.createEmptyBorder(10, 12, 10, 12)
                : BorderFactory.createEmptyBorder(8, 16, 8, 16));
        if (tipo == Tipo.MENU) {
            setHorizontalAlignment(LEFT);
        }
        setForeground(colorTexto());
    }

    public static Boton primario(String texto) { return new Boton(texto, Tipo.PRIMARIO); }
    public static Boton secundario(String texto) { return new Boton(texto, Tipo.SECUNDARIO); }
    public static Boton oscuro(String texto) { return new Boton(texto, Tipo.OSCURO); }
    public static Boton peligro(String texto) { return new Boton(texto, Tipo.PELIGRO); }

    /** Marca la opción del menú que está abierta. */
    public void setActivo(boolean activo) {
        this.activo = activo;
        setFont(getFont().deriveFont(activo ? Font.BOLD : Font.PLAIN));
        setForeground(colorTexto());
        repaint();
    }

    @Override
    public void setEnabled(boolean habilitado) {
        super.setEnabled(habilitado);
        setForeground(colorTexto());
    }

    private Color colorTexto() {
        if (!isEnabled() && tipo == Tipo.SECUNDARIO) {
            return new Color(0x9AA7B2);                  // gris: no se puede usar ahora
        }
        switch (tipo) {
            case SECUNDARIO:
                return Estilos.TURQUESA_TEXTO;
            case MENU:
                return activo ? Color.WHITE : Estilos.MENU_TEXTO;
            default:
                return Color.WHITE;
        }
    }

    private Color colorFondo() {
        boolean encima = getModel().isRollover();
        switch (tipo) {
            case PRIMARIO:
                return encima ? Estilos.TURQUESA_TEXTO : Estilos.VERDE;
            case SECUNDARIO:
                return encima ? Estilos.SELECCION : Color.WHITE;
            case OSCURO:
                return encima ? Estilos.AZUL_MEDIO : Estilos.AZUL;
            case PELIGRO:
                return encima ? new Color(0x8C1D18) : Estilos.ROJO;
            case MENU:
                return activo ? Estilos.VERDE : (encima ? Estilos.AZUL_MEDIO : null);
            default:
                return null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Color fondo = colorFondo();
        if (fondo != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (!isEnabled()) {
                fondo = new Color(fondo.getRed(), fondo.getGreen(), fondo.getBlue(), 110);   // apagado
            }
            g2.setColor(fondo);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            if (tipo == Tipo.SECUNDARIO) {
                g2.setColor(isEnabled() ? Estilos.VERDE : Estilos.BORDE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            }
            g2.dispose();
        }
        super.paintComponent(g);   // el texto lo pinta Swing
    }
}
