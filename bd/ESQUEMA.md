# Esquema de la base salud_vital (contrato 1)

Responsable: Juan Pablo Pillimue. Es la referencia de nombres para todo el equipo desde el domingo 6. Cualquier cambio se avisa en el grupo y se hace en el mismo Pull Request que cambia `01_ddl.sql`.

## Convenciones

- Tablas y columnas en minúsculas con guion bajo.
- Restricciones con nombre: `pk_<tabla>`, `fk_<tabla>_<qué referencia>`, `uq_<tabla>_<qué>`, `ck_<tabla>_<columna>`; índices `i_<tabla>_<columnas>`.
- `uq_persona_documento` y `uq_usuario_nombre` deben llamarse exactamente así (los usa `util/MensajesBD`).

## Correcciones de la Entrega 1 que afectan el esquema

El detalle completo (qué se corrigió, por qué y dónde) está en `docs/CORRECCIONES_ENTREGA1.md`.

- **Observación 3 (tipos de paciente):** ya no existe la entidad ni la tabla `tipo_paciente`. PACIENTE es un supertipo con una especialización **disjunta y total** en AFILIADO, PARTICULAR y CONVENIO. `paciente.categoria` es el discriminador. AFILIADO tiene datos propios en `paciente_afiliado` y CONVENIO en `paciente_convenio`. PARTICULAR no tiene datos propios, así que no lleva tabla.
- **Observación 4 (roles):** se eliminan las tablas `recepcionista` y `administrador` (y sus columnas `turno_laboral` y `cargo`). El rol pasa a ser la columna **`usuario.rol`**. EMPLEADO solo se especializa en MEDICO.
- **Observación 5 (actividades operativas):** se eliminan del modelo las relaciones REGISTRA (recepcionista–cita), ASIGNA_TURNO y SOLICITA_TURNO, que eran acciones de personas. Por eso **`cita` ya no tiene `id_recepcionista`**. El turno conserva solo sus datos: el paciente, el médico que lo atiende y el tipo de consulta.
- Con esto el esquema pasa de **25 a 23 tablas**. El encabezado de `bd/01_ddl.sql` todavía dice "25 tablas": lo corrige quien escribe el DDL.

## Valores exactos de estados y categorías

| Tabla y columna | Valores permitidos |
| --- | --- |
| cita.estado | programada, en curso, finalizada, cancelada, no asistio |
| turno.estado | en espera, atendido, cancelado |
| factura.estado_pago | pagada, pendiente |
| paciente.categoria | afiliado, particular, convenio (discriminador de la especialización de PACIENTE; corrección 3) |
| usuario.rol | recepcionista, administrador, director (corrección 4: antes eran `administrador.cargo` y la tabla `recepcionista`) |

## Tablas

Formato por tabla (ejemplo con `cita`; completar las 25 a partir de la sección 5 del plan maestro):

### cita

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_cita | INTEGER (identity) | No | pk_cita |
| id_paciente | INTEGER | No | fk_cita_paciente → paciente(id_persona) |
| id_medico | INTEGER | No | fk_cita_medico → medico(id_persona) |
| id_tipo_consulta | INTEGER | No | fk_cita_tipo_consulta → tipo_consulta(id_tipo_consulta) |
| fecha | DATE | No | |
| hora_programada | TIME | No | |
| estado | VARCHAR(20) | No | ck_cita_estado |
| hora_llegada | TIME | Sí | |
| fecha_creacion | TIMESTAMP | No | |
| fecha_cancelacion | TIMESTAMP | Sí | |
| motivo_cancelacion | VARCHAR(300) | Sí | |

> Corrección 4 y 5: se quitó la columna `id_recepcionista` (`fk_cita_recepcionista → recepcionista(id_persona)`).

### Pendientes de completar

persona · telefono_persona · paciente · paciente_afiliado · paciente_convenio · empleado · medico · usuario · especialidad · medico_especialidad · horario_medico · aseguradora · telefono_aseguradora · empresa · convenio · tipo_consulta · convenio_descuento · servicio_adicional · turno · atencion · cargo · factura

Eliminadas por las correcciones de la Entrega 1: ~~recepcionista~~ y ~~administrador~~ (observación 4) y ~~tipo_paciente~~ (observación 3, solo existía en el MER).
