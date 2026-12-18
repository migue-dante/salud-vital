package servicio;

import config.ModoDatos;
import dao.CatalogoDAO;
import modelo.Catalogo;
import modelo.ItemCatalogo;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Contrato 3: catálogos, tarifas y servicios (HU-13 a HU-15). Un catálogo en uso se desactiva, no se borra. */
public class CatalogoService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

    private final CatalogoDAO catalogoDAO = new CatalogoDAO();

    // DATOS DE MENTIRA: listas en memoria para que las pantallas se puedan probar sin base de datos.
    // Al cerrar el programa se pierden.
    private static final Map<Catalogo, List<ItemCatalogo>> DATOS = new EnumMap<>(Catalogo.class);

    static {
        DATOS.put(Catalogo.ESPECIALIDAD, new ArrayList<>(List.of(
                new ItemCatalogo(1, "Medicina general", "Consulta básica de adultos", true),
                new ItemCatalogo(2, "Pediatría", "Niños y adolescentes", true),
                new ItemCatalogo(3, "Odontología", "Salud oral", true))));
        DATOS.put(Catalogo.TIPO_CONSULTA, new ArrayList<>(List.of(
                new ItemCatalogo(1, "Consulta general", "45000", true),
                new ItemCatalogo(2, "Consulta especializada", "80000", true),
                new ItemCatalogo(3, "Consulta odontológica", "60000", true),
                new ItemCatalogo(4, "Urgencias", "120000", true))));
        DATOS.put(Catalogo.SERVICIO_ADICIONAL, new ArrayList<>(List.of(
                new ItemCatalogo(1, "Laboratorio clínico", "35000", true),
                new ItemCatalogo(2, "Radiografía", "60000", true),
                new ItemCatalogo(3, "Electrocardiograma", "50000", true),
                new ItemCatalogo(4, "Fisioterapia", "40000", true),
                new ItemCatalogo(5, "Vacuna", "10000", true))));
        DATOS.put(Catalogo.ASEGURADORA, new ArrayList<>(List.of(
                new ItemCatalogo(1, "Aseguradora Ejemplo", "900123456", true),
                new ItemCatalogo(2, "Aseguradora del Pacífico", "900987654", true))));
        DATOS.put(Catalogo.EMPRESA, new ArrayList<>(List.of(
                new ItemCatalogo(1, "Empresa Ejemplo S.A.S.", "800654321", true),
                new ItemCatalogo(2, "Transportes Ejemplo Ltda.", "800111222", true),
                new ItemCatalogo(3, "Colegio Ejemplo", "800333444", true))));
    }

    public List<ItemCatalogo> listar(Catalogo tipo) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            return catalogoDAO.listar(tipo);
        }
        return List.copyOf(DATOS.get(tipo));
    }

    /** Solo los activos: son los que salen en las listas de selección (HU-15 caso 1). */
    public List<ItemCatalogo> listarActivos(Catalogo tipo) throws SQLException {
        List<ItemCatalogo> activos = new ArrayList<>();
        for (ItemCatalogo i : listar(tipo)) {
            if (i.isActivo()) {
                activos.add(i);
            }
        }
        return activos;
    }

    /** Crea (id = 0) o modifica un registro. El nombre no se puede repetir dentro del mismo catálogo. */
    public int guardar(Catalogo tipo, ItemCatalogo item) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            // La restricción uq_<tabla>_nombre rechaza un nombre repetido y util.MensajesBD lo explica.
            if (item.getId() == 0) {
                return catalogoDAO.insertar(tipo, item.getNombre().trim(), item.getDetalle());
            }
            catalogoDAO.actualizar(tipo, item.getId(), item.getNombre().trim(), item.getDetalle());
            return item.getId();
        }
        List<ItemCatalogo> lista = DATOS.get(tipo);
        for (ItemCatalogo i : lista) {
            if (i.getId() != item.getId() && i.getNombre().equalsIgnoreCase(item.getNombre().trim())) {
                throw new IllegalArgumentException("Ya existe \"" + i.getNombre() + "\" en " + tipo.getTitulo().toLowerCase() + ".");
            }
        }
        if (item.getId() == 0) {
            int nuevoId = 1;
            for (ItemCatalogo i : lista) {
                if (i.getId() >= nuevoId) {
                    nuevoId = i.getId() + 1;
                }
            }
            lista.add(new ItemCatalogo(nuevoId, item.getNombre().trim(), item.getDetalle(), true));
            return nuevoId;
        }
        for (int k = 0; k < lista.size(); k++) {
            if (lista.get(k).getId() == item.getId()) {
                lista.set(k, item);
            }
        }
        return item.getId();
    }

    /** Un registro en uso no se borra: se desactiva y deja de salir en las listas (HU-15 caso 2). */
    public void cambiarActivo(Catalogo tipo, int id, boolean activo) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            catalogoDAO.cambiarActivo(tipo, id, activo);
            return;
        }
        List<ItemCatalogo> lista = DATOS.get(tipo);
        for (int k = 0; k < lista.size(); k++) {
            ItemCatalogo i = lista.get(k);
            if (i.getId() == id) {
                lista.set(k, new ItemCatalogo(i.getId(), i.getNombre(), i.getDetalle(), activo));
            }
        }
    }

    /** Nuevo costo de un tipo de consulta (HU-13). Las facturas viejas no cambian porque guardan su propio valor. */
    public void actualizarCosto(int idTipoConsulta, BigDecimal costo) throws SQLException {
        if (costo == null || costo.signum() < 0) {
            throw new IllegalArgumentException("El costo debe ser un número mayor o igual a 0.");
        }
        if (!DATOS_DE_MENTIRA) {
            // Se reusa SQL_TIPO_CONSULTA_ACTUALIZAR con el mismo nombre: no hace falta otra consulta.
            ItemCatalogo actual = buscarTipoConsulta(idTipoConsulta);
            if (actual == null) {
                throw new IllegalArgumentException("No existe ese tipo de consulta.");
            }
            catalogoDAO.actualizar(Catalogo.TIPO_CONSULTA, idTipoConsulta, actual.getNombre(), costo.toPlainString());
            return;
        }
        List<ItemCatalogo> tipos = DATOS.get(Catalogo.TIPO_CONSULTA);
        for (int k = 0; k < tipos.size(); k++) {
            ItemCatalogo i = tipos.get(k);
            if (i.getId() == idTipoConsulta) {
                tipos.set(k, new ItemCatalogo(i.getId(), i.getNombre(), costo.toPlainString(), i.isActivo()));
            }
        }
    }

    /** Costo vigente de un tipo de consulta. */
    public BigDecimal costoDe(int idTipoConsulta) throws SQLException {
        ItemCatalogo tipo = buscarTipoConsulta(idTipoConsulta);
        if (tipo == null) {
            return BigDecimal.ZERO;
        }
        return new BigDecimal(tipo.getDetalle());
    }

    /** El tipo de consulta con ese id, o null si no existe. */
    private ItemCatalogo buscarTipoConsulta(int idTipoConsulta) throws SQLException {
        for (ItemCatalogo i : listar(Catalogo.TIPO_CONSULTA)) {
            if (i.getId() == idTipoConsulta) {
                return i;
            }
        }
        return null;
    }
}
