package servicio;

import modelo.CitaNueva;
import modelo.CitaResumen;
import modelo.EstadoCita;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Contrato 3: citas (HU-06 a HU-08). */
public class CitaService {

    /** Agenda la cita. Real: valida horario del médico y choque (SQL_CITA_CHOQUE) dentro de una transacción. */
    public int agendar(CitaNueva c) throws SQLException {
        return 100;
    }

    /** Valor que el paciente debe en facturas pendientes; mayor que 0 dispara la alerta al agendar. */
    public BigDecimal deudaPendiente(int idPaciente) throws SQLException {
        return idPaciente == 2 ? new BigDecimal("45000") : BigDecimal.ZERO;   // DATOS DE MENTIRA
    }

    public List<CitaResumen> citasDelDia(LocalDate fecha) throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por CitaDAO cuando Kevin entregue SQL_CITA_LISTAR_DIA.
        return List.of(
                new CitaResumen(100, LocalTime.of(8, 0), "Ana María Torres Ruiz",
                        "Jorge Iván Rendón Castro", "Consulta general", EstadoCita.PROGRAMADA),
                new CitaResumen(101, LocalTime.of(9, 30), "Carlos Andrés Pérez Gómez",
                        "Paola Andrea Vélez Ríos", "Consulta especializada", EstadoCita.EN_CURSO));
    }

    /** Cancela una cita programada con su motivo (HU-07). */
    public void cancelar(int idCita, String motivo) throws SQLException {
        // Real: SQL_CITA_CANCELAR; si executeUpdate devuelve 0, la cita no estaba programada.
    }

    /** Registra la llegada: la cita pasa a "en curso" y se crea la atención, en una transacción. Devuelve el id de la atención. */
    public int registrarLlegada(int idCita) throws SQLException {
        return 1;
    }
}
