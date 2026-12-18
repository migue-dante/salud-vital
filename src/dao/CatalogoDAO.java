package dao;

import config.ConexionBD;
import modelo.Catalogo;
import modelo.ItemCatalogo;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Los cinco catálogos del administrador (HU-13, HU-15): especialidad, aseguradora, empresa, tipo_consulta y
 * servicio_adicional. El SQL está en bd/03_consultas.sql: cuatro consultas por catálogo, con la misma forma en los cinco.
 *
 * Para que un solo método sirva a los cinco, cada SQL_..._LISTAR devuelve las columnas con estos alias:
 *   id, nombre, detalle, activo
 * donde "detalle" es: la descripción (especialidad), el NIT (aseguradora y empresa), el costo_base
 * (tipo_consulta) o el precio_vigente (servicio_adicional). En empresa, "nombre" es la razón social.
 * Parámetros de las otras tres, iguales en los cinco catálogos:
 *   SQL_..._INSERTAR       1) nombre (String) 2) detalle (String; BigDecimal en tipo_consulta y servicio)
 *                          Hace: crea el registro activo. El id generado lo pide Java.
 *   SQL_..._ACTUALIZAR     1) nombre 2) detalle 3) id
 *   SQL_..._CAMBIAR_ACTIVO 1) activo (boolean) 2) id
 */
public class CatalogoDAO {

    // Ficha -> ID: SQL_ESPECIALIDAD_LISTAR | Parámetros: ninguno | Devuelve: id, nombre, detalle, activo
    private static final String SQL_ESPECIALIDAD_LISTAR = """
            SELECT id_especialidad AS id,
                   nombre,
                   descripcion AS detalle,
                   activo
            FROM especialidad
            ORDER BY nombre
            """;
    // Ficha -> ID: SQL_ESPECIALIDAD_INSERTAR | Parámetros: 1) nombre 2) descripción (o null)
    private static final String SQL_ESPECIALIDAD_INSERTAR = """
            INSERT INTO especialidad (nombre, descripcion, activo)
            VALUES (?, ?, TRUE)
            """;
    // Ficha -> ID: SQL_ESPECIALIDAD_ACTUALIZAR | Parámetros: 1) nombre 2) descripción 3) id_especialidad
    private static final String SQL_ESPECIALIDAD_ACTUALIZAR = """
            UPDATE especialidad
            SET nombre = ?,
                descripcion = ?
            WHERE id_especialidad = ?
            """;
    // Ficha -> ID: SQL_ESPECIALIDAD_CAMBIAR_ACTIVO | Parámetros: 1) activo (boolean) 2) id_especialidad
    private static final String SQL_ESPECIALIDAD_CAMBIAR_ACTIVO = """
            UPDATE especialidad
            SET activo = ?
            WHERE id_especialidad = ?
            """;

    // Ficha -> ID: SQL_ASEGURADORA_LISTAR | Parámetros: ninguno | Devuelve: id, nombre, detalle (nit), activo
    private static final String SQL_ASEGURADORA_LISTAR = """
            SELECT id_aseguradora AS id,
                   nombre,
                   nit AS detalle,
                   activo
            FROM aseguradora
            ORDER BY nombre
            """;
    // Ficha -> ID: SQL_ASEGURADORA_INSERTAR | Parámetros: 1) nombre 2) nit
    private static final String SQL_ASEGURADORA_INSERTAR = """
            INSERT INTO aseguradora (nombre, nit, activo)
            VALUES (?, ?, TRUE)
            """;
    // Ficha -> ID: SQL_ASEGURADORA_ACTUALIZAR | Parámetros: 1) nombre 2) nit 3) id_aseguradora
    private static final String SQL_ASEGURADORA_ACTUALIZAR = """
            UPDATE aseguradora
            SET nombre = ?,
                nit = ?
            WHERE id_aseguradora = ?
            """;
    // Ficha -> ID: SQL_ASEGURADORA_CAMBIAR_ACTIVO | Parámetros: 1) activo (boolean) 2) id_aseguradora
    private static final String SQL_ASEGURADORA_CAMBIAR_ACTIVO = """
            UPDATE aseguradora
            SET activo = ?
            WHERE id_aseguradora = ?
            """;

    // Ficha -> ID: SQL_EMPRESA_LISTAR | Parámetros: ninguno | Devuelve: id, nombre (razon_social), detalle (nit), activo
    private static final String SQL_EMPRESA_LISTAR = """
            SELECT id_empresa AS id,
                   razon_social AS nombre,
                   nit AS detalle,
                   activo
            FROM empresa
            ORDER BY razon_social
            """;
    // Ficha -> ID: SQL_EMPRESA_INSERTAR | Parámetros: 1) razón social 2) nit
    private static final String SQL_EMPRESA_INSERTAR = """
            INSERT INTO empresa (razon_social, nit, activo)
            VALUES (?, ?, TRUE)
            """;
    // Ficha -> ID: SQL_EMPRESA_ACTUALIZAR | Parámetros: 1) razón social 2) nit 3) id_empresa
    private static final String SQL_EMPRESA_ACTUALIZAR = """
            UPDATE empresa
            SET razon_social = ?,
                nit = ?
            WHERE id_empresa = ?
            """;
    // Ficha -> ID: SQL_EMPRESA_CAMBIAR_ACTIVO | Parámetros: 1) activo (boolean) 2) id_empresa
    private static final String SQL_EMPRESA_CAMBIAR_ACTIVO = """
            UPDATE empresa
            SET activo = ?
            WHERE id_empresa = ?
            """;

    // Ficha -> ID: SQL_TIPO_CONSULTA_LISTAR | Parámetros: ninguno | Devuelve: id, nombre, detalle (costo_base), activo
    private static final String SQL_TIPO_CONSULTA_LISTAR = """
            SELECT id_tipo_consulta AS id,
                   nombre,
                   costo_base AS detalle,
                   activo
            FROM tipo_consulta
            ORDER BY nombre
            """;
    // Ficha -> ID: SQL_TIPO_CONSULTA_INSERTAR | Parámetros: 1) nombre 2) costo_base (BigDecimal)
    private static final String SQL_TIPO_CONSULTA_INSERTAR = """
            INSERT INTO tipo_consulta (nombre, costo_base, activo)
            VALUES (?, ?, TRUE)
            """;
    // Ficha -> ID: SQL_TIPO_CONSULTA_ACTUALIZAR | Parámetros: 1) nombre 2) costo_base (BigDecimal) 3) id_tipo_consulta
    //          También la usa "Modificar costos" (HU-13): las facturas viejas no cambian porque guardan su costo.
    private static final String SQL_TIPO_CONSULTA_ACTUALIZAR = """
            UPDATE tipo_consulta
            SET nombre = ?,
                costo_base = ?
            WHERE id_tipo_consulta = ?
            """;
    // Ficha -> ID: SQL_TIPO_CONSULTA_CAMBIAR_ACTIVO | Parámetros: 1) activo (boolean) 2) id_tipo_consulta
    private static final String SQL_TIPO_CONSULTA_CAMBIAR_ACTIVO = """
            UPDATE tipo_consulta
            SET activo = ?
            WHERE id_tipo_consulta = ?
            """;

    // Ficha -> ID: SQL_SERVICIO_LISTAR | Parámetros: ninguno | Devuelve: id, nombre, detalle (precio_vigente), activo
    private static final String SQL_SERVICIO_LISTAR = """
            SELECT id_servicio AS id,
                   nombre,
                   precio_vigente AS detalle,
                   activo
            FROM servicio_adicional
            ORDER BY nombre
            """;
    // Ficha -> ID: SQL_SERVICIO_INSERTAR | Parámetros: 1) nombre 2) precio_vigente (BigDecimal)
    private static final String SQL_SERVICIO_INSERTAR = """
            INSERT INTO servicio_adicional (nombre, precio_vigente, activo)
            VALUES (?, ?, TRUE)
            """;
    // Ficha -> ID: SQL_SERVICIO_ACTUALIZAR | Parámetros: 1) nombre 2) precio_vigente (BigDecimal) 3) id_servicio
    //          Los cargos ya hechos no cambian porque guardan su precio_aplicado (HU-15 caso 3).
    private static final String SQL_SERVICIO_ACTUALIZAR = """
            UPDATE servicio_adicional
            SET nombre = ?,
                precio_vigente = ?
            WHERE id_servicio = ?
            """;
    // Ficha -> ID: SQL_SERVICIO_CAMBIAR_ACTIVO | Parámetros: 1) activo (boolean) 2) id_servicio
    private static final String SQL_SERVICIO_CAMBIAR_ACTIVO = """
            UPDATE servicio_adicional
            SET activo = ?
            WHERE id_servicio = ?
            """;

    /** Las cuatro consultas de un catálogo y el nombre de su llave (para pedir el id generado). */
    private static class Consultas {
        private final String llave;
        private final String listar;
        private final String insertar;
        private final String actualizar;
        private final String cambiarActivo;

        public Consultas(String llave, String listar, String insertar, String actualizar, String cambiarActivo) {
            this.llave = llave;
            this.listar = listar;
            this.insertar = insertar;
            this.actualizar = actualizar;
            this.cambiarActivo = cambiarActivo;
        }

        public String getLlave() {
            return llave;
        }

        public String getListar() {
            return listar;
        }

        public String getInsertar() {
            return insertar;
        }

        public String getActualizar() {
            return actualizar;
        }

        public String getCambiarActivo() {
            return cambiarActivo;
        }
    }

    private static final Map<Catalogo, Consultas> CONSULTAS = new EnumMap<>(Catalogo.class);

    static {
        CONSULTAS.put(Catalogo.ESPECIALIDAD, new Consultas("id_especialidad", SQL_ESPECIALIDAD_LISTAR,
                SQL_ESPECIALIDAD_INSERTAR, SQL_ESPECIALIDAD_ACTUALIZAR, SQL_ESPECIALIDAD_CAMBIAR_ACTIVO));
        CONSULTAS.put(Catalogo.ASEGURADORA, new Consultas("id_aseguradora", SQL_ASEGURADORA_LISTAR,
                SQL_ASEGURADORA_INSERTAR, SQL_ASEGURADORA_ACTUALIZAR, SQL_ASEGURADORA_CAMBIAR_ACTIVO));
        CONSULTAS.put(Catalogo.EMPRESA, new Consultas("id_empresa", SQL_EMPRESA_LISTAR,
                SQL_EMPRESA_INSERTAR, SQL_EMPRESA_ACTUALIZAR, SQL_EMPRESA_CAMBIAR_ACTIVO));
        CONSULTAS.put(Catalogo.TIPO_CONSULTA, new Consultas("id_tipo_consulta", SQL_TIPO_CONSULTA_LISTAR,
                SQL_TIPO_CONSULTA_INSERTAR, SQL_TIPO_CONSULTA_ACTUALIZAR, SQL_TIPO_CONSULTA_CAMBIAR_ACTIVO));
        CONSULTAS.put(Catalogo.SERVICIO_ADICIONAL, new Consultas("id_servicio", SQL_SERVICIO_LISTAR,
                SQL_SERVICIO_INSERTAR, SQL_SERVICIO_ACTUALIZAR, SQL_SERVICIO_CAMBIAR_ACTIVO));
    }

    public List<ItemCatalogo> listar(Catalogo tipo) throws SQLException {
        List<ItemCatalogo> lista = new ArrayList<>();
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, CONSULTAS.get(tipo).getListar());
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ItemCatalogo(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        leerDetalle(tipo, rs),
                        rs.getBoolean("activo")));
            }
        }
        return lista;
    }

    /** Crea el registro y devuelve su id. */
    public int insertar(Catalogo tipo, String nombre, String detalle) throws SQLException {
        Consultas c = CONSULTAS.get(tipo);
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, c.getInsertar(), new String[]{c.getLlave()})) {
            ps.setString(1, nombre);
            ponerDetalle(tipo, ps, 2, detalle);
            ps.executeUpdate();
            try (ResultSet llaves = ps.getGeneratedKeys()) {
                llaves.next();
                return llaves.getInt(1);
            }
        }
    }

    public void actualizar(Catalogo tipo, int id, String nombre, String detalle) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, CONSULTAS.get(tipo).getActualizar())) {
            ps.setString(1, nombre);
            ponerDetalle(tipo, ps, 2, detalle);
            ps.setInt(3, id);
            ps.executeUpdate();
        }
    }

    public void cambiarActivo(Catalogo tipo, int id, boolean activo) throws SQLException {
        try (Connection con = ConexionBD.getConnection();
             PreparedStatement ps = Sql.preparar(con, CONSULTAS.get(tipo).getCambiarActivo())) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** El dinero llega como NUMERIC: 45000.00 se muestra como "45000", igual que con los datos de prueba. */
    private static String leerDetalle(Catalogo tipo, ResultSet rs) throws SQLException {
        if (tipo.detalleEsDinero()) {
            BigDecimal valor = rs.getBigDecimal("detalle");
            return valor == null ? "0" : valor.stripTrailingZeros().toPlainString();
        }
        String texto = rs.getString("detalle");
        return texto == null ? "" : texto;
    }

    private static void ponerDetalle(Catalogo tipo, PreparedStatement ps, int posicion, String detalle)
            throws SQLException {
        if (tipo.detalleEsDinero()) {
            ps.setBigDecimal(posicion, new BigDecimal(detalle.trim()));   // costo o precio
        } else {
            ps.setString(posicion, detalle == null || detalle.isBlank() ? null : detalle.trim());
        }
    }
}
