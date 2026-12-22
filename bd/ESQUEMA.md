# Esquema de la base salud_vital (contrato 1)

Responsable: Juan Pablo Pillimue. Es la referencia de nombres para todo el equipo. Cualquier cambio se avisa en el grupo y se hace en el mismo Pull Request que cambia `01_ddl.sql`.

> **Estado (18 dic 2026): implementado en `bd/01_ddl.sql`.** Las 23 tablas salen del MER corregido de la Entrega 1 y de la sección 5 del plan maestro. El DDL sigue estas fichas al pie de la letra (mismos nombres de tablas, columnas y restricciones) y cada tabla lleva un comentario con la regla del MER que la produce. Si cambia un nombre, se corrige aquí, en `01_ddl.sql`, en `src/config/EsquemaEsperado.java` y en el DAO que lo use. La **Prueba de conexión** compara la base real con esta lista (23 tablas y 5 vistas) y dice qué falta o sobra.

## Convenciones

- Tablas y columnas en minúsculas con guion bajo.
- Restricciones con nombre: `pk_<tabla>`, `fk_<tabla>_<qué referencia>`, `uq_<tabla>_<qué>`, `ck_<tabla>_<columna>`; índices `i_<tabla>_<columnas>`.
- `uq_persona_documento` y `uq_usuario_nombre` deben llamarse exactamente así (los usa `util/MensajesBD`). `MensajesBD` también reconoce los demás nombres `uq_...` y `ck_...` de este documento para dar mensajes claros.
- Los identificadores marcados "(identity)" los genera la base al insertar. Java los pide de vuelta con `getGeneratedKeys`, así que el SQL no tiene que devolver nada extra.
- Los textos de estados, roles y categorías se guardan en minúscula y sin tildes, igual que en los enums de Java (`EstadoCita`, `Rol`, `SubtipoPaciente`).

## Correcciones de la Entrega 1 que afectan el esquema

El detalle completo (qué se corrigió, por qué y dónde) está en `docs/CORRECCIONES_ENTREGA1.md`.

- **Observación 3 (tipos de paciente):** ya no existe la entidad ni la tabla `tipo_paciente`. PACIENTE es un supertipo con una especialización **disjunta y total** en AFILIADO, PARTICULAR y CONVENIO. `paciente.categoria` es el discriminador. AFILIADO tiene datos propios en `paciente_afiliado` y CONVENIO en `paciente_convenio`. PARTICULAR no tiene datos propios, así que no lleva tabla.
- **Observación 4 (roles):** se eliminan las tablas `recepcionista` y `administrador` (y sus columnas `turno_laboral` y `cargo`). El rol pasa a ser la columna **`usuario.rol`**. EMPLEADO solo se especializa en MEDICO.
- **Observación 5 (actividades operativas):** se elimina del modelo la relación REGISTRA (recepcionista–cita), que era una acción de una persona. Por eso **`cita` ya no tiene `id_recepcionista`**. SOLICITA_TURNO y ASIGNA_TURNO se renombran a TIENE_TURNO y TURNO_CON: el turno conserva solo sus datos (el paciente, el médico que lo atiende y el tipo de consulta).
- Con esto el esquema pasa de **25 a 23 tablas** (el encabezado de `bd/01_ddl.sql` ya dice 23).

## Valores exactos de estados y categorías

| Tabla y columna | Valores permitidos |
| --- | --- |
| cita.estado | programada, en curso, finalizada, cancelada, no asistio |
| turno.estado | en espera, atendido, cancelado |
| factura.estado_pago | pagada, pendiente |
| factura.metodo_pago | efectivo, tarjeta, transferencia |
| paciente.categoria | afiliado, particular, convenio (discriminador de la especialización de PACIENTE; corrección 3) |
| usuario.rol | recepcionista, administrador, director (corrección 4: antes eran `administrador.cargo` y la tabla `recepcionista`) |
| persona.tipo_documento | CC, TI, CE, PA, RC |
| persona.sexo | F, M |
| horario_medico.dia_semana | 1 (lunes) a 7 (domingo), el mismo número que da `DayOfWeek.getValue()` en Java |

## Del MER a las tablas

Reglas de transformación (diapositivas del curso), aplicadas al MER corregido:

| Elemento del MER | Regla | Dónde queda |
| --- | --- | --- |
| Entidades fuertes | Una tabla con su llave | persona, especialidad, aseguradora, empresa, convenio, tipo_consulta, servicio_adicional, cita, turno, atencion, cargo, factura, usuario |
| PERSONA → PACIENTE / EMPLEADO (total, solapada) | Una tabla por subtipo con la misma llave del padre, que también es llave foránea al padre | paciente, empleado |
| PACIENTE → AFILIADO / PARTICULAR / CONVENIO (total, disjunta) | Igual; PARTICULAR no tiene datos propios, así que basta el discriminador | paciente.categoria, paciente_afiliado, paciente_convenio |
| EMPLEADO → MEDICO (parcial) | Igual | medico |
| Nombre y dirección (compuestos) | Una columna por componente | persona |
| Teléfono (multivaluado) | Tabla aparte con la llave del dueño + el valor | telefono_persona, telefono_aseguradora |
| Edad, duración de la atención, total de la factura (derivados) | No se guardan; se calculan al consultar | — |
| HORARIO_MEDICO (entidad débil) y TIENE_HORARIO (identificadora) | Llave = llave del médico + llave parcial | horario_medico |
| CODEUDA (PACIENTE–PACIENTE, 1:N) | Llave foránea a la misma tabla, acepta nulos | paciente.id_codeudor |
| SUPERVISA (MEDICO–MEDICO, 1:N) | Igual | medico.id_supervisor |
| TIENE_CITA, CITA_CON, CITA_ES_DE_TIPO (1:N) | Llave foránea en el lado N | cita.id_paciente, cita.id_medico, cita.id_tipo_consulta |
| TIENE_TURNO, TURNO_CON, TURNO_ES_DE_TIPO (1:N) | Igual | turno.id_paciente, turno.id_medico, turno.id_tipo_consulta |
| PROVIENE_DE_CITA, PROVIENE_DE_TURNO (1:1, parcial) | Llave foránea única y opcional en atencion | atencion.id_cita, atencion.id_turno |
| TIENE_CARGO, CORRESPONDE_A (1:N) | Llave foránea en cargo | cargo.id_atencion, cargo.id_servicio |
| TIENE_FACTURA (1:1) | Llave foránea única en factura | factura.id_atencion |
| TIENE_USUARIO (1:1) | Llave foránea única en usuario | usuario.id_persona |
| TIENE_ESPECIALIDAD (N:M) | Tabla nueva con las dos llaves | medico_especialidad |
| TIENE_DESCUENTO (N:M con atributo porcentaje) | Tabla nueva con las dos llaves + el atributo | convenio_descuento |
| ESTA_ASEGURADO (AFILIADO–ASEGURADORA, N:1) | Llave foránea en el subtipo | paciente_afiliado.id_aseguradora |
| PERTENECE_CONVENIO (subtipo CONVENIO–CONVENIO, N:1) | Llave foránea en el subtipo | paciente_convenio.id_convenio |
| TIENE_CONVENIO (EMPRESA–CONVENIO, 1:N; antes FIRMA) | Llave foránea en convenio | convenio.id_empresa |

## Orden de creación

Por dependencias de las llaves foráneas (una tabla se crea después de las que referencia). El bloque de limpieza del script borra en el orden inverso.

1. persona
2. telefono_persona
3. aseguradora
4. telefono_aseguradora
5. empresa
6. convenio
7. tipo_consulta
8. convenio_descuento
9. especialidad
10. servicio_adicional
11. paciente
12. paciente_afiliado
13. paciente_convenio
14. empleado
15. medico
16. usuario
17. medico_especialidad
18. horario_medico
19. cita
20. turno
21. atencion
22. cargo
23. factura

## Tablas

Formato por tabla: columna, tipo con longitud (PostgreSQL), si acepta nulos y la llave o restricción con su nombre. Las restricciones CHECK se describen en palabras.

### 1. persona

Supertipo de PACIENTE y EMPLEADO. Una persona puede ser las dos cosas (especialización solapada): un empleado que llega como paciente reusa su fila (HU-05 caso 4).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_persona | INTEGER (identity) | No | pk_persona |
| tipo_documento | VARCHAR(2) | No | ck_persona_tipo_documento: solo CC, TI, CE, PA o RC |
| num_documento | VARCHAR(20) | No | uq_persona_documento: el número no se repite (en el MER, num_documento es único; una TI pasa a CC con el mismo número) |
| primer_nombre | VARCHAR(40) | No | |
| segundo_nombre | VARCHAR(40) | Sí | |
| primer_apellido | VARCHAR(40) | No | |
| segundo_apellido | VARCHAR(40) | Sí | |
| fecha_nacimiento | DATE | Sí | Java la exige al registrar un paciente (decisión abierta 1) |
| sexo | CHAR(1) | Sí | ck_persona_sexo: solo F o M |
| email | VARCHAR(100) | Sí | |
| calle | VARCHAR(100) | Sí | |
| barrio | VARCHAR(60) | Sí | |
| ciudad | VARCHAR(60) | Sí | |

### 2. telefono_persona

Atributo multivaluado teléfono de PERSONA.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_persona | INTEGER | No | pk_telefono_persona (id_persona, telefono); fk_telefono_persona_persona → persona(id_persona) |
| telefono | VARCHAR(20) | No | parte de la llave primaria |

### 3. aseguradora

Catálogo (HU-15).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_aseguradora | INTEGER (identity) | No | pk_aseguradora |
| nombre | VARCHAR(60) | No | uq_aseguradora_nombre |
| nit | VARCHAR(20) | No | uq_aseguradora_nit |
| activo | BOOLEAN | No | verdadero al crearla; un catálogo en uso se desactiva, no se borra |

### 4. telefono_aseguradora

Atributo multivaluado teléfono de ASEGURADORA.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_aseguradora | INTEGER | No | pk_telefono_aseguradora (id_aseguradora, telefono); fk_telefono_aseguradora_aseguradora → aseguradora(id_aseguradora) |
| telefono | VARCHAR(20) | No | parte de la llave primaria |

### 5. empresa

Catálogo (HU-15). En pantalla, "nombre" es la razón social y "detalle" el NIT.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_empresa | INTEGER (identity) | No | pk_empresa |
| razon_social | VARCHAR(100) | No | uq_empresa_razon_social |
| nit | VARCHAR(20) | No | uq_empresa_nit |
| contacto | VARCHAR(100) | Sí | el formulario de catálogos no lo pide |
| activo | BOOLEAN | No | un catálogo en uso se desactiva, no se borra (HU-15 caso 2) |

### 6. convenio

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_convenio | INTEGER (identity) | No | pk_convenio |
| id_empresa | INTEGER | No | fk_convenio_empresa → empresa(id_empresa) (TIENE_CONVENIO) |
| nombre | VARCHAR(60) | No | |
| beneficios | VARCHAR(300) | Sí | |
| fecha_inicio | DATE | No | |
| fecha_fin | DATE | No | ck_convenio_fechas: fecha_fin es igual o posterior a fecha_inicio |
| activo | BOOLEAN | No | |

Vigente = activo y la fecha de hoy está entre fecha_inicio y fecha_fin. No se guarda: se calcula (HU-03, HU-14).

### 7. tipo_consulta

Catálogo con tarifa (HU-13, HU-15).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_tipo_consulta | INTEGER (identity) | No | pk_tipo_consulta |
| nombre | VARCHAR(60) | No | uq_tipo_consulta_nombre |
| costo_base | NUMERIC(12,2) | No | ck_tipo_consulta_costo: mayor o igual a 0 |
| activo | BOOLEAN | No | un catálogo en uso se desactiva, no se borra (HU-15 caso 2) |

### 8. convenio_descuento

Relación N:M TIENE_DESCUENTO entre CONVENIO y TIPO_CONSULTA, con su atributo.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_convenio | INTEGER | No | pk_convenio_descuento (id_convenio, id_tipo_consulta); fk_convenio_descuento_convenio → convenio(id_convenio) |
| id_tipo_consulta | INTEGER | No | fk_convenio_descuento_tipo_consulta → tipo_consulta(id_tipo_consulta) |
| porcentaje | NUMERIC(5,2) | No | ck_convenio_descuento_porcentaje: entre 0 y 100, incluidos |

### 9. especialidad

Catálogo (HU-15).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_especialidad | INTEGER (identity) | No | pk_especialidad |
| nombre | VARCHAR(60) | No | uq_especialidad_nombre |
| descripcion | VARCHAR(300) | Sí | |
| activo | BOOLEAN | No | |

### 10. servicio_adicional

Catálogo con precio (HU-10, HU-15).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_servicio | INTEGER (identity) | No | pk_servicio_adicional |
| nombre | VARCHAR(60) | No | uq_servicio_adicional_nombre |
| categoria | VARCHAR(30) | Sí | laboratorio, imágenes, terapia, vacunación… (el formulario no la pide) |
| precio_vigente | NUMERIC(12,2) | No | ck_servicio_adicional_precio: mayor o igual a 0 |
| activo | BOOLEAN | No | |

### 11. paciente

Subtipo de PERSONA y supertipo de AFILIADO, PARTICULAR y CONVENIO (corrección 3).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_persona | INTEGER | No | pk_paciente; fk_paciente_persona → persona(id_persona) |
| categoria | VARCHAR(20) | No | ck_paciente_categoria: solo afiliado, particular o convenio |
| fecha_registro | DATE | No | la fecha del día en que se registra |
| id_codeudor | INTEGER | Sí | fk_paciente_codeudor → paciente(id_persona) (CODEUDA); ck_paciente_codeudor: distinto de id_persona |

### 12. paciente_afiliado

Subtipo AFILIADO.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_persona | INTEGER | No | pk_paciente_afiliado; fk_paciente_afiliado_paciente → paciente(id_persona) |
| id_aseguradora | INTEGER | No | fk_paciente_afiliado_aseguradora → aseguradora(id_aseguradora) (ESTA_ASEGURADO) |
| num_afiliacion | VARCHAR(20) | No | |
| fecha_afiliacion | DATE | No | |

### 13. paciente_convenio

Subtipo CONVENIO.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_persona | INTEGER | No | pk_paciente_convenio; fk_paciente_convenio_paciente → paciente(id_persona) |
| id_convenio | INTEGER | No | fk_paciente_convenio_convenio → convenio(id_convenio) (PERTENECE_CONVENIO) |

### 14. empleado

Subtipo de PERSONA. Solo se especializa en MEDICO (corrección 4). Recepcionistas, administradores y director son empleados con un usuario y un rol.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_persona | INTEGER | No | pk_empleado; fk_empleado_persona → persona(id_persona) |
| fecha_contratacion | DATE | No | |
| salario | NUMERIC(12,2) | Sí | ck_empleado_salario: mayor o igual a 0 (decisión abierta 2) |
| activo | BOOLEAN | No | un médico no se borra, se desactiva (HU-16 caso 3) |

### 15. medico

Subtipo de EMPLEADO.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_persona | INTEGER | No | pk_medico; fk_medico_empleado → empleado(id_persona) |
| registro_medico | VARCHAR(20) | No | uq_medico_registro |
| anios_experiencia | SMALLINT | No | ck_medico_anios: mayor o igual a 0 |
| id_supervisor | INTEGER | Sí | fk_medico_supervisor → medico(id_persona) (SUPERVISA); ck_medico_supervisor: distinto de id_persona |

### 16. usuario

Solo los empleados que no son médicos tienen usuario (HU-17). El rol es un atributo (corrección 4).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_usuario | INTEGER (identity) | No | pk_usuario |
| id_persona | INTEGER | No | fk_usuario_empleado → empleado(id_persona); uq_usuario_empleado: un usuario por empleado (TIENE_USUARIO 1:1) |
| nombre_usuario | VARCHAR(30) | No | uq_usuario_nombre |
| contrasena_hash | VARCHAR(255) | No | el hash PBKDF2 de `seguridad.PasswordUtil`, nunca la clave |
| rol | VARCHAR(20) | No | ck_usuario_rol: solo recepcionista, administrador o director |
| activo | BOOLEAN | No | un usuario desactivado no puede entrar (HU-01) |

### 17. medico_especialidad

Relación N:M TIENE_ESPECIALIDAD.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_medico | INTEGER | No | pk_medico_especialidad (id_medico, id_especialidad); fk_medico_especialidad_medico → medico(id_persona) |
| id_especialidad | INTEGER | No | fk_medico_especialidad_especialidad → especialidad(id_especialidad) |

### 18. horario_medico

Entidad débil de MEDICO (relación identificadora TIENE_HORARIO). Llave parcial: día y hora de inicio.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_medico | INTEGER | No | pk_horario_medico (id_medico, dia_semana, hora_inicio); fk_horario_medico_medico → medico(id_persona) |
| dia_semana | SMALLINT | No | ck_horario_medico_dia: de 1 a 7 |
| hora_inicio | TIME | No | |
| hora_fin | TIME | No | ck_horario_medico_horas: hora_fin posterior a hora_inicio |

### 19. cita

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_cita | INTEGER (identity) | No | pk_cita |
| id_paciente | INTEGER | No | fk_cita_paciente → paciente(id_persona) (TIENE_CITA) |
| id_medico | INTEGER | No | fk_cita_medico → medico(id_persona) (CITA_CON) |
| id_tipo_consulta | INTEGER | No | fk_cita_tipo_consulta → tipo_consulta(id_tipo_consulta) (CITA_ES_DE_TIPO) |
| fecha | DATE | No | |
| hora_programada | TIME | No | |
| estado | VARCHAR(20) | No | ck_cita_estado: solo los cinco estados de la tabla de valores |
| hora_llegada | TIME | Sí | se llena al registrar la llegada (HU-08) |
| fecha_creacion | TIMESTAMP | No | el momento en que se agenda |
| fecha_cancelacion | TIMESTAMP | Sí | |
| motivo_cancelacion | VARCHAR(300) | Sí | ck_cita_cancelacion (opcional): si el estado es cancelada, fecha_cancelacion y motivo_cancelacion tienen valor |

- Índices: i_cita_medico_fecha (id_medico, fecha) para la disponibilidad y el choque, i_cita_paciente (id_paciente) para el reporte de citas por paciente.
- "Un médico no tiene dos citas activas a la misma fecha y hora" no es un UNIQUE simple, porque una cita cancelada no debe bloquear la hora. Java ya lo valida dentro de la transacción de `CitaService.agendar`. Si Juan Pablo quiere que la base también lo garantice, puede usar un índice único parcial llamado uq_cita_medico_activa (decisión abierta 3).

> Corrección 4 y 5: se quitó la columna `id_recepcionista` (`fk_cita_recepcionista → recepcionista(id_persona)`).

### 20. turno

Paciente sin cita (HU-09). Corrección 5: no guarda quién lo asignó.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_turno | INTEGER (identity) | No | pk_turno |
| id_paciente | INTEGER | No | fk_turno_paciente → paciente(id_persona) (TIENE_TURNO) |
| id_medico | INTEGER | No | fk_turno_medico → medico(id_persona) (TURNO_CON) |
| id_tipo_consulta | INTEGER | No | fk_turno_tipo_consulta → tipo_consulta(id_tipo_consulta) (TURNO_ES_DE_TIPO) |
| fecha | DATE | No | uq_turno_numero: la pareja (fecha, num_turno) no se repite |
| num_turno | SMALLINT | No | ck_turno_numero: mayor que 0 |
| hora_asignacion | TIME | No | |
| estado | VARCHAR(20) | No | ck_turno_estado: solo en espera, atendido o cancelado |

### 21. atencion

La consulta que de verdad ocurre. Viene de una cita o de un turno, nunca de los dos.

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_atencion | INTEGER (identity) | No | pk_atencion |
| id_cita | INTEGER | Sí | fk_atencion_cita → cita(id_cita); uq_atencion_cita (PROVIENE_DE_CITA 1:1) |
| id_turno | INTEGER | Sí | fk_atencion_turno → turno(id_turno); uq_atencion_turno (PROVIENE_DE_TURNO 1:1) |
| hora_inicio | TIME | No | |
| hora_fin | TIME | Sí | ck_atencion_horas: si tiene valor, es igual o posterior a hora_inicio (HU-25 caso 2) |
| observaciones | VARCHAR(300) | Sí | |

- ck_atencion_origen: exactamente una de las dos columnas id_cita e id_turno tiene valor.
- La fecha de la atención es la de su cita o su turno; no se repite aquí para no guardar el mismo dato dos veces.

### 22. cargo

Un servicio adicional cargado a una atención (reemplaza a DETALLE_FACTURA y a la N:M CARGA). Con id propio se puede cargar dos veces el mismo servicio (HU-10 caso 3).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_cargo | INTEGER (identity) | No | pk_cargo |
| id_atencion | INTEGER | No | fk_cargo_atencion → atencion(id_atencion) (TIENE_CARGO); índice i_cargo_atencion |
| id_servicio | INTEGER | No | fk_cargo_servicio → servicio_adicional(id_servicio) (CORRESPONDE_A) |
| fecha_hora | TIMESTAMP | No | el momento en que se carga |
| cantidad | SMALLINT | No | ck_cargo_cantidad: mayor que 0 |
| precio_aplicado | NUMERIC(12,2) | No | ck_cargo_precio: mayor o igual a 0; congela el precio del momento (HU-15 caso 3) |

### 23. factura

Una por atención. Una deuda es una factura pendiente (HU-12).

| Columna | Tipo | Nulo | Llave o restricción |
| --- | --- | --- | --- |
| id_factura | INTEGER (identity) | No | pk_factura |
| num_factura | VARCHAR(20) | No | uq_factura_numero; Java lo arma como F-0001, F-0002… (decisión abierta 4) |
| id_atencion | INTEGER | No | fk_factura_atencion → atencion(id_atencion); uq_factura_atencion (TIENE_FACTURA 1:1) |
| fecha_emision | DATE | No | |
| costo_consulta | NUMERIC(12,2) | No | ck_factura_costo: mayor o igual a 0; el costo del tipo de consulta en ese momento |
| porcentaje_descuento | NUMERIC(5,2) | No | ck_factura_porcentaje: entre 0 y 100; el descuento del convenio en ese momento (0 si no hay) |
| estado_pago | VARCHAR(20) | No | ck_factura_estado_pago: solo pagada o pendiente |
| metodo_pago | VARCHAR(20) | Sí | ck_factura_metodo_pago: solo efectivo, tarjeta o transferencia |
| fecha_pago | DATE | Sí | |

- ck_factura_pago: si está pagada, metodo_pago y fecha_pago tienen valor; si está pendiente, los dos están vacíos.
- **El total no se guarda** (atributo derivado [total] del MER): total = costo_consulta − costo_consulta × porcentaje_descuento / 100 + la suma de cantidad × precio_aplicado de los cargos de su atención. Se calcula en la consulta o en la vista `v_factura_total` de `04_vistas.sql`.
- costo_consulta y porcentaje_descuento no son redundantes: dependen de la factura (de cuándo se emitió), no del catálogo. Si mañana cambia la tarifa, las facturas viejas no cambian (HU-13 caso 3).

## Reglas que no caben en una restricción (las valida Java)

| Regla | Dónde la valida Java |
| --- | --- |
| La categoría del paciente coincide con su subtabla (afiliado → paciente_afiliado, convenio → paciente_convenio, particular → ninguna) | `PacienteService.validarSubtipo` y las transacciones de `PacienteService.registrar` y `actualizar` |
| El descuento solo aplica si el convenio del paciente está activo y vigente hoy | consulta `SQL_DESCUENTO_DEL_PACIENTE` en `ConvenioDAO` |
| Un médico no tiene dos franjas que se crucen el mismo día (un CHECK solo mira una fila) | `MedicoService.guardar`, antes de abrir la transacción |
| La cita cae dentro del horario del médico y no choca con otra | `MedicoService.disponibles` y la transacción de `CitaService.agendar` |
| Solo transiciones de estado válidas (programada → en curso, cancelada o no asistio; en curso → finalizada; en espera → atendido o cancelado; pendiente → pagada) | `EstadoCita.puedePasarA` y las consultas que cambian estado "solo si está en …" |
| Solo se cargan servicios a una atención abierta (sin hora de fin) | transacción de `AtencionService.agregarCargo` |
| No se factura sin hora de fin ni dos veces | transacción de `FacturaService.generarFactura` |

## Decisiones (cómo quedaron en `01_ddl.sql`; Juan Pablo puede cambiarlas)

1. **persona.fecha_nacimiento y persona.sexo aceptan nulos**, porque el formulario de médicos no los pide. Java los exige al registrar un paciente. La otra opción es agregarlos al formulario de médicos y dejarlos obligatorios.
2. **empleado.salario acepta nulos** por la misma razón (ningún formulario lo pide). fecha_contratacion la pone la consulta `SQL_EMPLEADO_INSERTAR` con la fecha del día.
3. **Choque de citas:** se valida en Java (`CitaService.agendar`) **y** en la base con el índice único parcial `uq_cita_medico_activa` (id_medico, fecha, hora_programada) `WHERE estado IN ('programada', 'en curso')`. El índice cubre el caso de dos recepcionistas agendando la misma hora al mismo tiempo.
4. **num_factura:** Java lo arma con el número siguiente (cantidad de facturas + 1) dentro de la transacción de facturar (F-0001, F-0002…). uq_factura_numero impide que se repita.
5. **Vistas** (`04_vistas.sql`): v_medicos_especialidad, v_citas_detalle, v_atencion_detalle (trae paciente, médico, tipo y fecha de la cita o del turno), v_factura_total (calcula el total derivado) y v_deudas. Varias consultas de los DAO las usan.
