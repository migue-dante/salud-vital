package dao;

import config.ConexionBD;
import modelo.ConvenioNuevo;
import modelo.ConvenioResumen;
import modelo.DescuentoConvenio;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a convenio y convenio_descuento (relación TIENE_DESCUENTO). HU-03, HU-04, HU-14. El SQL lo entrega Kevin.
 * Los métodos que reciben un Connection son pasos de la transacción de ConvenioService.guardar.
 */
public class ConvenioDAO {

    // Ficha -> ID: SQL_CONVENIO_LISTAR | Parámetros: ninguno
    //          Devuelve: id_convenio, id_empresa, nombre, empresa (razón social), beneficios, fecha_inicio,
    //                    fecha_fin, activo (ordenados por nombre)
    private static final String SQL_CONVENIO_LISTAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_CONVENIO_DESCUENTOS | Parámetros: 1) id del convenio (int)
    //          Devuelve: id_tipo_consulta, tipo_consulta (nombre), porcentaje
    private static final String SQL_CONVENIO_DESCUENTOS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_CONVENIO_INSERTAR | Parámetros: 1) id de la empresa 2) nombre 3) beneficios (o null)
    //          4) fecha_inicio (LocalDate) 5) fecha_fin (LocalDate)
    //          Hace: crea el convenio activo. El id_convenio generado lo pide Java.
    private static final String SQL_CONVENIO_INSERTAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_CONVENIO_ACTUALIZAR | Parámetros: 1) id de la empresa 2) nombre 3) beneficios
    //          4) fecha_inicio 5) fecha_fin 6) id del convenio
    private static final String SQL_CONVENIO_ACTUALIZAR = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_CONVENIO_BORRAR_DESCUENTOS | Parámetros: 1) id del convenio (int)
    //          Hace: borra todos los descuentos de ese convenio (se vuelven a insertar los de la pantalla).
    private static final String SQL_CONVENIO_BORRAR_DESCUENTOS = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_CONVENIO_INSERTAR_DESCUENTO | Parámetros: 1) id del convenio 2) id del tipo de consulta
    //          3) porcentaje (BigDecimal, de 0 a 100)
    private static final String SQL_CONVENIO_INSERTAR_DESCUENTO = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    // Ficha -> ID: SQL_DESCUENTO_DEL_PACIENTE | Parámetros: 1) id del paciente (int) 2) id del tipo de consulta
    //          (int) 3) fecha de hoy (LocalDate)
    //          Devuelve: porcentaje del convenio del paciente para ese tipo de consulta, solo si el convenio
    //          está activo y la fecha está entre fecha_inicio y fecha_fin. Ninguna fila = sin descuento.
    private static final String SQL_DESCUENTO_DEL_PACIENTE = """
            /* SQL DEL EQUIPO: pegar aquí la consulta de Kevin tal cual está en bd/03_consultas.sql */
            """;

    public List<ConvenioResumen> listar() throws SQLException {
        List<ConvenioResumen> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_CONVENIO_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ConvenioResumen(
                        rs.getInt("id_convenio"),
                        rs.getInt("id_empresa"),
                        rs.getString("nombre"),
                        rs.getString("empresa"),
                        rs.getString("beneficios"),
                        rs.getObject("fecha_inicio", LocalDate.class),
                        rs.getObject("fecha_fin", LocalDate.class),
                        rs.getBoolean("activo")));
            }
        }
        return lista;
    }

    public List<DescuentoConvenio> descuentos(int idConvenio) throws SQLException {
        List<DescuentoConvenio> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_CONVENIO_DESCUENTOS)) {
            ps.setInt(1, idConvenio);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new DescuentoConvenio(
                            rs.getInt("id_tipo_consulta"),
                            rs.getString("tipo_consulta"),
                            rs.getBigDecimal("porcentaje")));
                }
            }
        }
        return lista;
    }

    /** Paso 1 de guardar un convenio nuevo. Devuelve su id. */
    public int insertar(Connection con, ConvenioNuevo c) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_CONVENIO_INSERTAR, new String[]{"id_convenio"})) {
            ps.setInt(1, c.getIdEmpresa());
            ps.setString(2, c.getNombre());
            ps.setString(3, c.getBeneficios());
            ps.setObject(4, c.getFechaInicio());
            ps.setObject(5, c.getFechaFin());
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    /** Paso 1 de guardar un convenio que ya existe. */
    public void actualizar(Connection con, ConvenioNuevo c) throws SQLException {
        try (PreparedStatement ps = Sql.preparar(con, SQL_CONVENIO_ACTUALIZAR)) {
            ps.setInt(1, c.getIdEmpresa());
            ps.setString(2, c.getNombre());
            ps.setString(3, c.getBeneficios());
            ps.setObject(4, c.getFechaInicio());
            ps.setObject(5, c.getFechaFin());
            ps.setInt(6, c.getIdConvenio());
            ps.executeUpdate();
        }
    }

    /** Paso 2: los descuentos del convenio quedan iguales a los de la pantalla (borrar y volver a insertar). */
    public void reemplazarDescuentos(Connection con, int idConvenio, List<DescuentoConvenio> descuentos)
            throws SQLException {
        try (PreparedStatement borrar = Sql.preparar(con, SQL_CONVENIO_BORRAR_DESCUENTOS)) {
            borrar.setInt(1, idConvenio);
            borrar.executeUpdate();
        }
        if (descuentos.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = Sql.preparar(con, SQL_CONVENIO_INSERTAR_DESCUENTO)) {
            for (DescuentoConvenio d : descuentos) {
                ps.setInt(1, idConvenio);
                ps.setInt(2, d.getIdTipoConsulta());
                ps.setBigDecimal(3, d.getPorcentaje());
                ps.addBatch();                                // todos en un solo viaje a la base
            }
            ps.executeBatch();
        }
    }

    /** Porcentaje de descuento vigente hoy para ese paciente y tipo de consulta; 0 si no tiene convenio vigente. */
    public BigDecimal descuentoDelPaciente(int idPaciente, int idTipoConsulta, LocalDate hoy) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, SQL_DESCUENTO_DEL_PACIENTE)) {
            ps.setInt(1, idPaciente);
            ps.setInt(2, idTipoConsulta);
            ps.setObject(3, hoy);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal("porcentaje") : BigDecimal.ZERO;
            }
        }
    }
}
