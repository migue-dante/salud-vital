package servicio;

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
    private static final boolean DATOS_DE_MENTIRA = true;      // false cuando exista la base (README, sección 4)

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
        return listar(tipo).stream().filter(ItemCatalogo::activo).toList();
    }

    /** Crea (id = 0) o modifica un registro. El nombre no se puede repetir dentro del mismo catálogo. */
    public int guardar(Catalogo tipo, ItemCatalogo item) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            // La restricción uq_<tabla>_nombre rechaza un nombre repetido y util.MensajesBD lo explica.
            if (item.id() == 0) {
                return catalogoDAO.insertar(tipo, item.nombre().trim(), item.detalle());
            }
            catalogoDAO.actualizar(tipo, item.id(), item.nombre().trim(), item.detalle());
            return item.id();
        }
        List<ItemCatalogo> lista = DATOS.get(tipo);
        for (ItemCatalogo i : lista) {
            if (i.id() != item.id() && i.nombre().equalsIgnoreCase(item.nombre().trim())) {
                throw new IllegalArgumentException("Ya existe \"" + i.nombre() + "\" en " + tipo.titulo().toLowerCase() + ".");
            }
        }
        if (item.id() == 0) {
            int nuevoId = lista.stream().mapToInt(ItemCatalogo::id).max().orElse(0) + 1;
            lista.add(new ItemCatalogo(nuevoId, item.nombre().trim(), item.detalle(), true));
            return nuevoId;
        }
        lista.replaceAll(i -> i.id() == item.id() ? item : i);
        return item.id();
    }

    /** Un registro en uso no se borra: se desactiva y deja de salir en las listas (HU-15 caso 2). */
    public void cambiarActivo(Catalogo tipo, int id, boolean activo) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            catalogoDAO.cambiarActivo(tipo, id, activo);
            return;
        }
        DATOS.get(tipo).replaceAll(i -> i.id() == id ? new ItemCatalogo(i.id(), i.nombre(), i.detalle(), activo) : i);
    }

    /** Nuevo costo de un tipo de consulta (HU-13). Las facturas viejas no cambian porque guardan su propio valor. */
    public void actualizarCosto(int idTipoConsulta, BigDecimal costo) throws SQLException {
        if (costo == null || costo.signum() < 0) {
            throw new IllegalArgumentException("El costo debe ser un número mayor o igual a 0.");
        }
        if (!DATOS_DE_MENTIRA) {
            // Se reusa SQL_TIPO_CONSULTA_ACTUALIZAR con el mismo nombre: así Kevin no escribe otra consulta.
            ItemCatalogo actual = listar(Catalogo.TIPO_CONSULTA).stream()
                    .filter(i -> i.id() == idTipoConsulta).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No existe ese tipo de consulta."));
            catalogoDAO.actualizar(Catalogo.TIPO_CONSULTA, idTipoConsulta, actual.nombre(), costo.toPlainString());
            return;
        }
        DATOS.get(Catalogo.TIPO_CONSULTA).replaceAll(i -> i.id() == idTipoConsulta
                ? new ItemCatalogo(i.id(), i.nombre(), costo.toPlainString(), i.activo()) : i);
    }

    /** Costo vigente de un tipo de consulta. */
    public BigDecimal costoDe(int idTipoConsulta) throws SQLException {
        return listar(Catalogo.TIPO_CONSULTA).stream()
                .filter(i -> i.id() == idTipoConsulta)
                .map(i -> new BigDecimal(i.detalle()))
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }
}
