package vista.recepcion;

import modelo.PacienteResumen;
import servicio.PacienteService;
import util.MensajesBD;
import vista.comun.Estilos;
import vista.comun.FormHelper;
import vista.comun.TablaHelper;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class PacientesPanel extends JPanel {
    private final PacienteService servicio = new PacienteService();
    private final JTextField txtBuscar = new JTextField(20);
    private final JButton btnBuscar = new JButton("Buscar");
    private final JButton btnNuevo = new JButton("Nuevo paciente");
    private final DefaultTableModel modelo =
            TablaHelper.modeloSoloLectura("Documento", "Nombre", "Categoría");

    public PacientesPanel() {
        super(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel arriba = new JPanel(new BorderLayout());
        arriba.add(Estilos.titulo("Pacientes"), BorderLayout.NORTH);
        arriba.add(new FormHelper()
                .campo("Documento o nombre:", txtBuscar)
                .botones(btnNuevo, btnBuscar)
                .panel(), BorderLayout.CENTER);

        add(arriba, BorderLayout.NORTH);
        add(new JScrollPane(TablaHelper.tabla(modelo)), BorderLayout.CENTER);

        btnBuscar.addActionListener(e -> buscar());
        txtBuscar.addActionListener(e -> buscar());      // Enter también busca
        btnNuevo.addActionListener(e -> abrirRegistro());
    }

    private void buscar() {
        String texto = txtBuscar.getText().trim();
        if (texto.length() < 3) {                        // se valida antes de llamar al servicio
            JOptionPane.showMessageDialog(this, "Escriba al menos 3 caracteres.",
                    "Buscar", JOptionPane.WARNING_MESSAGE);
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
                        modelo.addRow(new Object[]{p.documento(), p.nombreCompleto(), p.categoria()});
                    }
                    if (modelo.getRowCount() == 0) {
                        JOptionPane.showMessageDialog(PacientesPanel.this, "No se encontraron pacientes.");
                    }
                } catch (InterruptedException | ExecutionException ex) {
                    mostrarError(ex);
                }
            }
        }.execute();
    }

    private void abrirRegistro() {
        // Siguiente paso: un JDialog con el formulario de registro.
        // Los campos de aseguradora o de convenio aparecen según la categoría elegida.
        JOptionPane.showMessageDialog(this, "Formulario de registro: siguiente paso.");
    }

    private void mostrarError(Exception ex) {
        Throwable causa = ex.getCause();                 // SwingWorker envuelve el error real
        String mensaje = (causa instanceof SQLException sql)
                ? MensajesBD.traducir(sql)
                : "No se pudo completar la operación.";
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
    }
}
