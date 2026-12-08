package servicio;

import modelo.Catalogo;
import modelo.ItemCatalogo;

import java.sql.SQLException;
import java.util.List;

/** Contrato 3: catálogos, tarifas y servicios (HU-13 a HU-15). Un catálogo en uso se desactiva, no se borra. */
public class CatalogoService {

    public List<ItemCatalogo> listar(Catalogo tipo) throws SQLException {
        // DATOS DE MENTIRA: se reemplaza por CatalogoDAO cuando Kevin entregue las consultas de catálogos.
        return switch (tipo) {
            case ESPECIALIDAD -> List.of(
                    new ItemCatalogo(1, "Medicina general", "Consulta básica", true),
                    new ItemCatalogo(2, "Pediatría", "Niños y adolescentes", true));
            case TIPO_CONSULTA -> List.of(
                    new ItemCatalogo(1, "Consulta general", "45000", true),
                    new ItemCatalogo(2, "Consulta especializada", "80000", true));
            case SERVICIO_ADICIONAL -> List.of(
                    new ItemCatalogo(1, "Laboratorio clínico", "35000", true),
                    new ItemCatalogo(2, "Vacuna", "10000", true));
            case ASEGURADORA -> List.of(new ItemCatalogo(1, "Aseguradora Ejemplo", "900123456", true));
            case EMPRESA -> List.of(new ItemCatalogo(1, "Empresa Ejemplo S.A.S.", "800654321", true));
        };
    }

    public int guardar(Catalogo tipo, ItemCatalogo item) throws SQLException {
        // TODO real: INSERT o UPDATE según si item.id() es 0.
        return 3;
    }

    public void desactivar(Catalogo tipo, int id) throws SQLException {
        // TODO real: UPDATE ... activo = false (no se borra porque puede estar en uso).
    }
}
