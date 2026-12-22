package servicio;

import config.ConexionBD;
import config.ModoDatos;
import dao.AtencionDAO;
import dao.CitaDAO;
import dao.FacturaDAO;
import modelo.CitaNueva;
import modelo.CitaResumen;
import modelo.EstadoCita;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Contrato 3: citas (HU-06 a HU-08). */
public class CitaService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

    private final CitaDAO citaDAO = new CitaDAO();
    private final AtencionDAO atencionDAO = new AtencionDAO();
    private final FacturaDAO facturaDAO = new FacturaDAO();

    /**
     * Agenda la cita en una transacción: revisar el choque y crear la cita van juntos,
     * para que nadie más agende al médico a esa hora entre los dos pasos (HU-06 caso 2).
     */
    public int agendar(CitaNueva c) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return 100;
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // empieza la transacción (BEGIN)
            try {
                if (citaDAO.existeChoque(con, c.getIdMedico(), c.getFecha(), c.getHora())) {
                    throw new IllegalArgumentException("El médico ya tiene una cita a esa hora. Elija otra hora.");
                }
                // CORRECCIÓN ENTREGA 1 (obs. 4 y 5): antes se pasaba Sesion.getIdEmpleado() como la recepcionista
                // que agenda (relación REGISTRA). Se quitó: es una actividad operativa y recepcionista es un rol.
                int idCita = citaDAO.insertar(con, c);
                con.commit();                                  // todo bien: queda guardada (COMMIT)
                return idCita;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // algo falló: no queda nada a medias (ROLLBACK)
                throw e;
            }
        }
    }

    /** Valor que el paciente debe en facturas pendientes; mayor que 0 dispara la alerta al agendar (HU-06 caso 3). */
    public BigDecimal deudaPendiente(int idPaciente) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return facturaDAO.deudaTotal(idPaciente);
        }
        switch (idPaciente) {                                  // DATOS DE MENTIRA
            case 1:
                return new BigDecimal("36000");
            case 2:
                return new BigDecimal("45000");
            default:
                return BigDecimal.ZERO;
        }
    }

    public List<CitaResumen> citasDelDia(LocalDate fecha) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return citaDAO.delDia(fecha);
        }
        return List.of(
                new CitaResumen(100, LocalTime.of(8, 0), "Ana María Torres Ruiz",
                        "Jorge Iván Rendón Castro", "Consulta general", EstadoCita.PROGRAMADA),
                new CitaResumen(101, LocalTime.of(9, 30), "Carlos Andrés Pérez Gómez",
                        "Paola Andrea Vélez Ríos", "Consulta especializada", EstadoCita.EN_CURSO),
                new CitaResumen(102, LocalTime.of(10, 0), "Laura Sofía Mejía Díaz",
                        "Jorge Iván Rendón Castro", "Consulta general", EstadoCita.FINALIZADA),
                new CitaResumen(103, LocalTime.of(11, 0), "Andrés Felipe Torres Lozano",
                        "Paola Andrea Vélez Ríos", "Consulta especializada", EstadoCita.CANCELADA),
                new CitaResumen(104, LocalTime.of(14, 0), "María Elena Torres Cifuentes",
                        "Jorge Iván Rendón Castro", "Consulta general", EstadoCita.PROGRAMADA));
    }

    /** Cancela una cita programada con su motivo y la fecha de hoy (HU-07). */
    public void cancelar(int idCita, String motivo) throws SQLException {
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Escriba el motivo de la cancelación.");
        }
        if (!DATOS_DE_MENTIRA && citaDAO.cancelar(idCita, motivo.trim()) == 0) {
            throw new IllegalArgumentException("Solo se puede cancelar una cita programada.");   // HU-07 caso 2
        }
    }

    /**
     * Registra la llegada (HU-08): la cita pasa a "en curso" y se crea su atención. Son dos escrituras en
     * tablas distintas, así que van en una transacción: o quedan las dos o ninguna. Devuelve el id de la atención.
     */
    public int registrarLlegada(int idCita) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            return 1;
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN
            try {
                if (citaDAO.registrarLlegada(con, idCita) == 0) {
                    throw new IllegalArgumentException("Solo se puede registrar la llegada de una cita programada.");
                }
                int idAtencion = atencionDAO.insertarDesdeCita(con, idCita);
                con.commit();                                  // COMMIT
                return idAtencion;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // ROLLBACK: la cita sigue programada
                throw e;
            }
        }
    }

    /** La hora pasó y el paciente no llegó: la cita pasa a "no asistio" (HU-08 caso 3). */
    public void marcarNoAsistio(int idCita) throws SQLException {
        if (!DATOS_DE_MENTIRA && citaDAO.marcarNoAsistio(idCita) == 0) {
            throw new IllegalArgumentException("Solo una cita programada puede quedar como no asistió.");
        }
    }
}
