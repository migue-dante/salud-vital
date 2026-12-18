package servicio;

import config.ConexionBD;
import dao.PacienteDAO;
import dao.PersonaDAO;
import modelo.DatosPersona;
import modelo.PacienteNuevo;
import modelo.PacienteResumen;
import modelo.SubtipoPaciente;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Contrato 3: pacientes (HU-05). */
public class PacienteService {
    /** true mientras Kevin no entregue las consultas de pacientes (README, sección 4). */
    private static final boolean DATOS_DE_MENTIRA = true;

    private static final List<PacienteResumen> PRUEBA = List.of(
            new PacienteResumen(1, "1112223334", "Ana María Torres Ruiz", SubtipoPaciente.AFILIADO),
            new PacienteResumen(2, "94512870", "Carlos Andrés Pérez Gómez", SubtipoPaciente.CONVENIO),
            new PacienteResumen(3, "1006543210", "Laura Sofía Mejía Díaz", SubtipoPaciente.PARTICULAR),
            new PacienteResumen(4, "29876123", "María Elena Torres Cifuentes", SubtipoPaciente.AFILIADO),
            new PacienteResumen(5, "1144098765", "Andrés Felipe Torres Lozano", SubtipoPaciente.PARTICULAR));

    private final PacienteDAO pacienteDAO = new PacienteDAO();
    private final PersonaDAO personaDAO = new PersonaDAO();

    /** Busca pacientes por documento o por nombre. */
    public List<PacienteResumen> buscar(String texto) throws SQLException {
        if (DATOS_DE_MENTIRA) {
            String t = texto.toLowerCase();
            List<PacienteResumen> encontrados = new ArrayList<>();
            for (PacienteResumen p : PRUEBA) {
                if (p.getDocumento().contains(t) || p.getNombreCompleto().toLowerCase().contains(t)) {
                    encontrados.add(p);
                }
            }
            return encontrados;
        }
        return pacienteDAO.buscar(texto);
    }

    /** El paciente con ese documento exacto, o null si no está registrado (HU-04 caso 3). */
    public PacienteResumen buscarPorDocumento(String documento) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return pacienteDAO.porDocumento(documento.trim());
        }
        for (PacienteResumen p : PRUEBA) {
            if (p.getDocumento().equals(documento.trim())) {
                return p;
            }
        }
        return null;
    }

    /** Registra persona + paciente + subtipo + teléfonos en una sola transacción. Devuelve el id. */
    public int registrar(PacienteNuevo p) throws SQLException {
        validarSubtipo(p);                       // CORRECCIÓN ENTREGA 1 (obs. 3)
        if (DATOS_DE_MENTIRA && PRUEBA.stream().anyMatch(x -> x.getDocumento().equals(p.getNumDocumento()))) {
            throw new IllegalArgumentException("Ya existe un paciente con el documento " + p.getNumDocumento() + ".");
        }
        if (DATOS_DE_MENTIRA) {
            return 6;
        }
        try (Connection con = ConexionBD.getConnection()) {
            con.setAutoCommit(false);                          // BEGIN: persona + teléfonos + paciente + subtipo
            try {
                Integer existente = personaDAO.idPorDocumento(con, p.getNumDocumento());
                int id;
                if (existente != null) {
                    // HU-05 caso 4: la persona ya existe (por ejemplo, un empleado). Se reutiliza y solo
                    // se crea el paciente, porque PERSONA → PACIENTE / EMPLEADO es una especialización solapada.
                    id = existente;
                    if (pacienteDAO.existe(con, id)) {
                        throw new IllegalArgumentException("Ya existe un paciente con el documento " + p.getNumDocumento() + ".");
                    }
                } else {
                    id = personaDAO.insertar(con, DatosPersona.de(p));
                    personaDAO.insertarTelefonos(con, id, p.getTelefonos());
                }
                pacienteDAO.insertar(con, id, p.getCategoria(), p.getIdCodeudor());
                switch (p.getCategoria()) {                    // CORRECCIÓN ENTREGA 1 (obs. 3): la subtabla del subtipo
                    case AFILIADO:
                        pacienteDAO.insertarAfiliado(con, id, p.getIdAseguradora(), p.getNumAfiliacion().trim(),
                                p.getFechaAfiliacion());
                        break;
                    case CONVENIO:
                        pacienteDAO.insertarConvenio(con, id, p.getIdConvenio());
                        break;
                    case PARTICULAR:
                        break;
                }
                con.commit();                                  // COMMIT
                return id;
            } catch (SQLException | RuntimeException e) {
                con.rollback();                                // ROLLBACK: no queda una persona sin paciente
                throw e;
            }
        }
    }

    /**
     * CORRECCIÓN ENTREGA 1 (observación 3): reglas de la especialización PACIENTE -> AFILIADO / PARTICULAR / CONVENIO.
     * Antes la categoría era una referencia a la entidad TIPO_PACIENTE y nada impedía mezclar datos de
     * subtipos distintos. Ahora la especialización es disjunta (un solo subtipo) y total (siempre uno):
     *  - afiliado:   exige aseguradora, número y fecha de afiliación, y no lleva convenio (HU-05 caso 1).
     *  - convenio:   exige el convenio empresarial y no lleva datos de afiliación (HU-05 caso 2).
     *  - particular: no lleva datos de ningún otro subtipo.
     * La pantalla ya valida lo mismo; aquí se repite para que ninguna otra llamada pueda saltarse la regla.
     */
    private static void validarSubtipo(PacienteNuevo p) {
        if (p.getCategoria() == null) {
            throw new IllegalArgumentException("Elija si el paciente es afiliado, particular o de convenio.");
        }
        boolean datosAfiliado = p.getIdAseguradora() != null || p.getNumAfiliacion() != null || p.getFechaAfiliacion() != null;
        boolean datosConvenio = p.getIdConvenio() != null;
        switch (p.getCategoria()) {
            case AFILIADO:
                if (p.getIdAseguradora() == null || p.getNumAfiliacion() == null || p.getNumAfiliacion().isBlank()
                        || p.getFechaAfiliacion() == null) {
                    throw new IllegalArgumentException("Un afiliado necesita aseguradora, número y fecha de afiliación.");
                }
                if (datosConvenio) {
                    throw new IllegalArgumentException("Un afiliado no puede tener también un convenio.");
                }
                break;
            case CONVENIO:
                if (!datosConvenio) {
                    throw new IllegalArgumentException("Elija el convenio empresarial del paciente.");
                }
                if (datosAfiliado) {
                    throw new IllegalArgumentException("Un paciente de convenio no lleva datos de afiliación.");
                }
                break;
            case PARTICULAR:
                if (datosAfiliado || datosConvenio) {
                    throw new IllegalArgumentException("Un paciente particular no lleva aseguradora ni convenio.");
                }
                break;
        }
    }
}
