package config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Las 23 tablas de bd/ESQUEMA.md con sus columnas, en el orden de creación.
 * Es el contrato 1 escrito en Java para que PruebaConexion compare la base real con lo acordado:
 * si el DDL usa otro nombre, la prueba lo dice y se corrige aquí, en ESQUEMA.md y en el DAO que lo use.
 * No es SQL: solo nombres.
 */
public final class EsquemaEsperado {
    private EsquemaEsperado() { }

    /** Restricciones cuyo nombre exacto usa util.MensajesBD (README, convenciones de ESQUEMA.md). */
    public static final Map<String, String> RESTRICCIONES_CON_NOMBRE = Map.of(
            "uq_persona_documento", "persona",
            "uq_usuario_nombre", "usuario");

    public static final Map<String, List<String>> TABLAS = new LinkedHashMap<>();

    /** Las vistas de bd/04_vistas.sql. Varias consultas de los DAO las usan, así que tienen que existir. */
    public static final List<String> VISTAS = List.of(
            "v_medicos_especialidad", "v_citas_detalle", "v_atencion_detalle", "v_factura_total", "v_deudas");

    static {
        tabla("persona", "id_persona", "tipo_documento", "num_documento", "primer_nombre", "segundo_nombre",
                "primer_apellido", "segundo_apellido", "fecha_nacimiento", "sexo", "email", "calle", "barrio", "ciudad");
        tabla("telefono_persona", "id_persona", "telefono");
        tabla("aseguradora", "id_aseguradora", "nombre", "nit", "activo");
        tabla("telefono_aseguradora", "id_aseguradora", "telefono");
        tabla("empresa", "id_empresa", "razon_social", "nit", "contacto", "activo");
        tabla("convenio", "id_convenio", "id_empresa", "nombre", "beneficios", "fecha_inicio", "fecha_fin", "activo");
        tabla("tipo_consulta", "id_tipo_consulta", "nombre", "costo_base", "activo");
        tabla("convenio_descuento", "id_convenio", "id_tipo_consulta", "porcentaje");
        tabla("especialidad", "id_especialidad", "nombre", "descripcion", "activo");
        tabla("servicio_adicional", "id_servicio", "nombre", "categoria", "precio_vigente", "activo");
        tabla("paciente", "id_persona", "categoria", "fecha_registro", "id_codeudor");
        tabla("paciente_afiliado", "id_persona", "id_aseguradora", "num_afiliacion", "fecha_afiliacion");
        tabla("paciente_convenio", "id_persona", "id_convenio");
        tabla("empleado", "id_persona", "fecha_contratacion", "salario", "activo");
        tabla("medico", "id_persona", "registro_medico", "anios_experiencia", "id_supervisor");
        tabla("usuario", "id_usuario", "id_persona", "nombre_usuario", "contrasena_hash", "rol", "activo");
        tabla("medico_especialidad", "id_medico", "id_especialidad");
        tabla("horario_medico", "id_medico", "dia_semana", "hora_inicio", "hora_fin");
        tabla("cita", "id_cita", "id_paciente", "id_medico", "id_tipo_consulta", "fecha", "hora_programada", "estado",
                "hora_llegada", "fecha_creacion", "fecha_cancelacion", "motivo_cancelacion");
        tabla("turno", "id_turno", "id_paciente", "id_medico", "id_tipo_consulta", "fecha", "num_turno",
                "hora_asignacion", "estado");
        tabla("atencion", "id_atencion", "id_cita", "id_turno", "hora_inicio", "hora_fin", "observaciones");
        tabla("cargo", "id_cargo", "id_atencion", "id_servicio", "fecha_hora", "cantidad", "precio_aplicado");
        tabla("factura", "id_factura", "num_factura", "id_atencion", "fecha_emision", "costo_consulta",
                "porcentaje_descuento", "estado_pago", "metodo_pago", "fecha_pago");
    }

    private static void tabla(String nombre, String... columnas) {
        TABLAS.put(nombre, List.of(columnas));
    }
}
