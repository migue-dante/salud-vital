package vista.comun;

import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;

/**
 * Campo para elegir una fecha con flechas (arriba/abajo cambian el día) o escribiéndola como 15/12/2026.
 * Es un JSpinner de Swing, sin librerías externas; siempre tiene una fecha válida.
 */
public class CampoFecha extends JSpinner {
    private static final ZoneId ZONA = ZoneId.systemDefault();

    public CampoFecha(LocalDate inicial) {
        super(new SpinnerDateModel(aDate(inicial), null, null, Calendar.DAY_OF_MONTH));
        setEditor(new JSpinner.DateEditor(this, "dd/MM/yyyy"));
        setPreferredSize(new Dimension(130, 30));
    }

    public LocalDate getFecha() {
        return ((Date) getValue()).toInstant().atZone(ZONA).toLocalDate();
    }

    public void setFecha(LocalDate fecha) {
        setValue(aDate(fecha));
    }

    /** Lo que se hace cada vez que cambia la fecha (con las flechas o al escribirla). */
    public void alCambiar(Runnable accion) {
        addChangeListener(e -> accion.run());
    }

    private static Date aDate(LocalDate fecha) {
        return Date.from(fecha.atStartOfDay(ZONA).toInstant());
    }
}
