package util;

import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Convierte errores de PostgreSQL en mensajes que entiende el usuario.
 * Las restricciones tienen nombre (bd/ESQUEMA.md, convenciones), así que el nombre que viene en el error
 * dice exactamente qué regla se rompió.
 */
public final class MensajesBD {
    private MensajesBD() { }

    /** Nombre de la restricción → mensaje. Si el DDL usa otro nombre, se cambia aquí. */
    private static final Map<String, String> POR_RESTRICCION = new LinkedHashMap<>();

    static {
        // UNIQUE (código 23505)
        POR_RESTRICCION.put("uq_persona_documento", "Ya existe una persona registrada con ese documento.");
        POR_RESTRICCION.put("uq_usuario_nombre", "Ese nombre de usuario ya está en uso.");
        POR_RESTRICCION.put("uq_usuario_empleado", "Ese empleado ya tiene usuario.");
        POR_RESTRICCION.put("uq_medico_registro", "Ya existe un médico con ese registro médico.");
        POR_RESTRICCION.put("uq_cita_medico_activa", "El médico ya tiene una cita a esa hora. Elija otra hora.");
        POR_RESTRICCION.put("uq_turno_numero", "Otro turno tomó ese número al mismo tiempo. Intente de nuevo.");
        POR_RESTRICCION.put("uq_factura_numero", "Otra factura tomó ese número al mismo tiempo. Intente de nuevo.");
        POR_RESTRICCION.put("uq_factura_atencion", "Esa atención ya tiene factura.");
        POR_RESTRICCION.put("uq_atencion_cita", "Esa cita ya tiene una atención.");
        POR_RESTRICCION.put("uq_atencion_turno", "Ese turno ya tiene una atención.");
        POR_RESTRICCION.put("uq_aseguradora_nit", "Ya existe una aseguradora con ese NIT.");
        POR_RESTRICCION.put("uq_empresa_nit", "Ya existe una empresa con ese NIT.");
        POR_RESTRICCION.put("pk_medico_especialidad", "Esa especialidad quedó repetida en el médico.");
        POR_RESTRICCION.put("pk_horario_medico", "Hay dos franjas del mismo día que empiezan a la misma hora.");
        POR_RESTRICCION.put("pk_empleado", "Esa persona ya está registrada como empleado.");
        // CHECK (código 23514)
        POR_RESTRICCION.put("ck_atencion_horas", "La hora de fin no puede ser anterior a la hora de inicio.");
        POR_RESTRICCION.put("ck_horario_medico_horas", "En el horario, la hora de inicio debe ser antes de la de fin.");
        POR_RESTRICCION.put("ck_convenio_fechas", "La fecha de fin del convenio no puede ser anterior a la de inicio.");
        POR_RESTRICCION.put("ck_convenio_descuento_porcentaje", "El descuento debe estar entre 0 % y 100 %.");
        POR_RESTRICCION.put("ck_paciente_codeudor", "Un paciente no puede ser su propio codeudor.");
        POR_RESTRICCION.put("ck_medico_supervisor", "Un médico no puede ser su propio supervisor.");
        POR_RESTRICCION.put("ck_cargo_cantidad", "La cantidad debe ser mayor que 0.");
    }

    public static String traducir(SQLException e) {
        String codigo = e.getSQLState();                       // código estándar del error
        String texto = e.getMessage() == null ? "" : e.getMessage();

        if ("23505".equals(codigo) || "23514".equals(codigo)) {    // UNIQUE / PK repetida o CHECK
            for (Map.Entry<String, String> r : POR_RESTRICCION.entrySet()) {
                if (texto.contains(r.getKey())) {
                    return r.getValue();
                }
            }
        }
        if ("23505".equals(codigo)) {                           // se repitió un valor UNIQUE o PK
            if (texto.contains("_nombre") || texto.contains("_razon_social")) {
                return "Ese nombre ya existe y no se puede repetir.";   // uq_<catálogo>_nombre (HU-15)
            }
            return "Ese dato ya existe y no se puede repetir.";
        }
        if ("23503".equals(codigo)) {                           // llave foránea
            return "No se puede: el registro relacionado no existe o todavía se está usando.";
        }
        if ("23514".equals(codigo)) {                           // CHECK
            return "Algún valor no cumple las reglas (por ejemplo, un precio negativo).";
        }
        if ("23502".equals(codigo)) {                           // NOT NULL
            return "Falta un dato obligatorio.";
        }
        if ("42P01".equals(codigo) || "42703".equals(codigo)) { // tabla, vista o columna que no existe
            return "La base no tiene una tabla, vista o columna que se esperaba. Corra la Prueba de conexión para ver cuál.";
        }
        if ("SV001".equals(codigo)) {                           // lanzado por dao.Sql: la constante sigue vacía
            return texto + ".";
        }
        if (codigo != null && codigo.startsWith("08")) {        // problemas de conexión
            return "No hay conexión con la base de datos.";
        }
        if ("28P01".equals(codigo)) {                           // clave incorrecta
            return "Usuario o clave de PostgreSQL incorrectos. Revise bd.properties o las variables de entorno.";
        }
        if ("3D000".equals(codigo)) {                           // la base no existe
            return "La base salud_vital no existe. Créela en pgAdmin (README, sección 2).";
        }
        if (texto.startsWith("Falta configurar la variable")) { // lanzado por ConexionBD
            return texto + ". Revise el README.";
        }
        return "Ocurrió un error inesperado con la base de datos.";
    }
}
