# Esquema de la base salud_vital (contrato 1)

Responsable: Juan Pablo Pillimue. Es la referencia de nombres para todo el equipo desde el domingo 6. Cualquier cambio se avisa en el grupo y se hace en el mismo Pull Request que cambia `01_ddl.sql`.

## Convenciones

- Tablas y columnas en minúsculas con guion bajo.
- Restricciones con nombre: `pk_<tabla>`, `fk_<tabla>_<qué referencia>`, `uq_<tabla>_<qué>`, `ck_<tabla>_<columna>`; índices `i_<tabla>_<columnas>`.
- `uq_persona_documento` y `uq_usuario_nombre` deben llamarse exactamente así (los usa `util/MensajesBD`).

## Valores exactos de estados y categorías

| Tabla y columna | Valores permitidos |
| --- | --- |
| cita.estado | programada, en curso, finalizada, cancelada, no asistio |
| turno.estado | en espera, atendido, cancelado |
| factura.estado_pago | pagada, pendiente |
| paciente.categoria | afiliado, particular, convenio |
| administrador.cargo | administrador, director |
| recepcionista.turno_laboral | manana, tarde, noche |

## Tablas

Formato por tabla (ejemplo con `cita`; completar las 25 a partir de la sección 5 del plan maestro):

### cita

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_cita | INTEGER (identity) | No | pk_cita |
| id_paciente | INTEGER | No | fk_cita_paciente → paciente(id_persona) |
| id_medico | INTEGER | No | fk_cita_medico → medico(id_persona) |
| id_tipo_consulta | INTEGER | No | fk_cita_tipo_consulta → tipo_consulta(id_tipo_consulta) |
| id_recepcionista | INTEGER | No | fk_cita_recepcionista → recepcionista(id_persona) |
| fecha | DATE | No | |
| hora_programada | TIME | No | |
| estado | VARCHAR(20) | No | ck_cita_estado |
| hora_llegada | TIME | Sí | |
| fecha_creacion | TIMESTAMP | No | |
| fecha_cancelacion | TIMESTAMP | Sí | |
| motivo_cancelacion | VARCHAR(300) | Sí | |

### Pendientes de completar

persona · telefono_persona · paciente · paciente_afiliado · paciente_convenio · empleado · medico · recepcionista · administrador · usuario · especialidad · medico_especialidad · horario_medico · aseguradora · telefono_aseguradora · empresa · convenio · tipo_consulta · convenio_descuento · servicio_adicional · turno · atencion · cargo · factura
