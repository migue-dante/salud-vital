# Catálogo de consultas (contrato 2)

Responsable: Kevin López. Cada fila es una consulta que la aplicación necesita. La consulta está escrita y comentada en `bd/03_consultas.sql` (mismo ID) y pegada igual en la constante del DAO indicado; si algo cambia, se cambia en los dos lados.

Estado: `pendiente` · `probada` (en pgAdmin) · `entregada` (ya está en el DAO).

> **21 dic 2026:** las 98 consultas están `entregadas` y probadas desde la aplicación contra PostgreSQL 16 con `01_ddl.sql` + `04_vistas.sql` + `02_datos_prueba.sql`. En `03_consultas.sql` cada una tiene su explicación ("Cómo funciona") para la sustentación.

Cómo se usa:

- Los nombres de tablas y columnas salen de `bd/ESQUEMA.md`. Encima de cada constante del DAO está la misma ficha.
- "Devuelve" son los **nombres exactos** de las columnas del resultado (con alias si hace falta), porque Java las lee por nombre.
- "Hace … con la fecha/hora actual" quiere decir que ese valor lo pone la consulta, no Java.
- Si una constante quedara vacía, Java avisa "Falta pegar la consulta del equipo en ClaseDAO.metodo" en vez de fallar sin explicación (`dao/Sql.java`).
- Orden sugerido: primero la sección 1 (login, pacientes y citas), luego la 2 (atención y caja), la 3 (administración) y la 4 (reportes).

## 1. Login, pacientes y citas

| ID | Va en | Qué hace | Parámetros, en orden | Devuelve (columnas exactas) | HU | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| SQL_USUARIO_LOGIN | UsuarioDAO.buscarParaLogin | Trae el usuario con su hash, si está activo y su rol ('recepcionista', 'administrador' o 'director'). **Corrección Entrega 1 (obs. 4):** el rol es la columna `usuario.rol`, ya no sale de las tablas recepcionista y administrador | 1) nombre de usuario (String) | id_usuario, id_persona, contrasena_hash, activo, rol | HU-01 | entregada |
| SQL_PACIENTE_BUSCAR | PacienteDAO.buscar | Busca pacientes por documento o por nombre. **Corrección Entrega 1 (obs. 3):** `categoria` es la columna discriminadora de paciente, no una tabla tipo_paciente | 1) texto (String, Java le agrega %) | id_persona, num_documento, nombre_completo, categoria | HU-05 | entregada |
| SQL_PACIENTE_POR_DOCUMENTO | PacienteDAO.porDocumento | El paciente con ese número de documento exacto | 1) número de documento (String) | id_persona, num_documento, nombre_completo, categoria (ninguna fila si no es paciente) | HU-04, HU-06, HU-09 | entregada |
| SQL_PERSONA_POR_DOCUMENTO | PersonaDAO.idPorDocumento | La persona con ese número de documento, sea paciente o empleado | 1) número de documento (String) | id_persona | HU-05 caso 4 | entregada |
| SQL_PACIENTE_EXISTE | PacienteDAO.existe | Dice si esa persona ya es paciente | 1) id_persona (int) | cantidad | HU-05 | entregada |
| SQL_PERSONA_INSERTAR | PersonaDAO.insertar | Crea la persona (Java pide el id_persona generado) | 1) tipo_documento 2) num_documento 3) primer_nombre 4) segundo_nombre 5) primer_apellido 6) segundo_apellido 7) fecha_nacimiento 8) sexo ('F' o 'M') 9) email 10) calle 11) barrio 12) ciudad. Del 4 en adelante pueden ir en null, menos el 5 | Filas afectadas: 1 | HU-05, HU-16 | entregada |
| SQL_PERSONA_INSERTAR_TELEFONO | PersonaDAO.insertarTelefonos | Guarda un teléfono (Java la repite por cada uno) | 1) id_persona (int) 2) teléfono (String) | Filas afectadas: 1 | HU-05 | entregada |
| SQL_PACIENTE_INSERTAR | PacienteDAO.insertar | Crea el paciente con la fecha de hoy como fecha_registro | 1) id_persona 2) categoria ('afiliado', 'particular' o 'convenio') 3) id del codeudor (int o null) | Filas afectadas: 1 | HU-05 | entregada |
| SQL_PACIENTE_INSERTAR_AFILIADO | PacienteDAO.insertarAfiliado | Subtipo AFILIADO (corrección 3) | 1) id_persona 2) id_aseguradora 3) num_afiliacion (String) 4) fecha_afiliacion (LocalDate) | Filas afectadas: 1 | HU-05 caso 1 | entregada |
| SQL_PACIENTE_INSERTAR_CONVENIO | PacienteDAO.insertarConvenio | Subtipo CONVENIO (corrección 3) | 1) id_persona 2) id_convenio | Filas afectadas: 1 | HU-05 caso 2 | entregada |
| SQL_PACIENTE_CARGAR | PacienteDAO.cargar | Todos los datos de un paciente para abrirlo en el formulario. Con LEFT JOIN, las columnas de la subtabla que no le toca llegan en null | 1) id_persona (int) | tipo_documento, num_documento, primer_nombre, segundo_nombre, primer_apellido, segundo_apellido, fecha_nacimiento, sexo, email, calle, barrio, ciudad, categoria, id_codeudor, id_aseguradora, num_afiliacion, fecha_afiliacion, id_convenio | HU-05 caso 6 | entregada |
| SQL_PACIENTE_POR_ID | PacienteDAO.porId | El paciente con ese id (para mostrar el codeudor) | 1) id_persona (int) | id_persona, num_documento, nombre_completo, categoria | HU-05 caso 6 | entregada |
| SQL_PERSONA_TELEFONOS | PersonaDAO.telefonos | Los teléfonos de una persona | 1) id_persona (int) | telefono (una fila por cada uno) | HU-05 caso 6 | entregada |
| SQL_PERSONA_ACTUALIZAR | PersonaDAO.actualizar | Corrige los datos de la persona | 1 a 12) los mismos de SQL_PERSONA_INSERTAR 13) id_persona (int) | Filas afectadas: 1 | HU-05 caso 6 | entregada |
| SQL_PERSONA_BORRAR_TELEFONOS | PersonaDAO.reemplazarTelefonos | Quita los teléfonos; los nuevos se guardan con SQL_PERSONA_INSERTAR_TELEFONO en la misma transacción | 1) id_persona (int) | Filas afectadas: las que tenía | HU-05 caso 6 | entregada |
| SQL_PACIENTE_ACTUALIZAR | PacienteDAO.actualizar | Cambia la categoría y el codeudor; fecha_registro no se toca | 1) categoria 2) id del codeudor (int o null) 3) id_persona (int) | Filas afectadas: 1 | HU-05 caso 6 | entregada |
| SQL_PACIENTE_BORRAR_AFILIADO | PacienteDAO.borrarSubtipo | Quita la fila de afiliado antes de guardar la subtabla nueva | 1) id_persona (int) | Filas afectadas: 0 o 1 | HU-05 caso 6 | entregada |
| SQL_PACIENTE_BORRAR_CONVENIO | PacienteDAO.borrarSubtipo | Quita la fila de convenio antes de guardar la subtabla nueva | 1) id_persona (int) | Filas afectadas: 0 o 1 | HU-05 caso 6 | entregada |
| SQL_CITA_CHOQUE | CitaDAO.existeChoque | Cuenta las citas activas del médico en esa fecha y hora | 1) id del médico (int) 2) fecha (LocalDate) 3) hora (LocalTime) | cantidad | HU-06 | entregada |
| SQL_CITA_INSERTAR | CitaDAO.insertar | Crea la cita en estado programada con la fecha y hora actuales como fecha_creacion (Java pide el id_cita generado) | 1) id paciente 2) id médico 3) id tipo de consulta 4) fecha (LocalDate) 5) hora (LocalTime). **Corrección Entrega 1 (obs. 4 y 5):** se quitó el id de la recepcionista | Filas afectadas: 1 | HU-06 | entregada |
| SQL_FACTURA_DEUDA_TOTAL | FacturaDAO.deudaTotal | Lo que debe el paciente: suma de los totales de sus facturas pendientes | 1) id del paciente (int) | deuda (0 si no debe nada) | HU-06 caso 3 | entregada |
| SQL_CITA_LISTAR_DIA | CitaDAO.delDia | Citas de un día, ordenadas por hora | 1) fecha (LocalDate) | id_cita, hora_programada, paciente, medico, tipo_consulta, estado | HU-07, HU-08 | entregada |
| SQL_CITA_CANCELAR | CitaDAO.cancelar | Pasa a cancelada una cita, solo si está programada, con la fecha actual y el motivo | 1) motivo (String) 2) id de la cita (int) | Filas afectadas: 1 o 0 | HU-07 | entregada |
| SQL_CITA_LLEGADA | CitaDAO.registrarLlegada | Pasa la cita a en curso con la hora actual como hora_llegada, solo si está programada | 1) id de la cita (int) | Filas afectadas: 1 o 0 | HU-08 | entregada |
| SQL_ATENCION_INSERTAR_CITA | AtencionDAO.insertarDesdeCita | Crea la atención de esa cita con la hora actual como hora_inicio (Java pide el id_atencion) | 1) id de la cita (int) | Filas afectadas: 1 | HU-08 | entregada |
| SQL_CITA_NO_ASISTIO | CitaDAO.marcarNoAsistio | Pasa la cita a no asistio, solo si está programada | 1) id de la cita (int) | Filas afectadas: 1 o 0 | HU-08 caso 3 | entregada |

## 2. Turnos, atención y caja

| ID | Va en | Qué hace | Parámetros, en orden | Devuelve (columnas exactas) | HU | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| SQL_TURNO_MEDICO_LIBRE | TurnoDAO.medicoLibre | Médicos activos de la especialidad cuyo horario de ese día cubre esa hora y sin una atención abierta (sin hora de fin) | 1) id de la especialidad 2) día de la semana (int, 1 = lunes … 7 = domingo) 3) hora (LocalTime) | id_medico, medico | HU-09 casos 1 y 2 | entregada |
| SQL_TURNO_SIGUIENTE_NUMERO | TurnoDAO.siguienteNumero | El número que le toca al turno nuevo | 1) fecha (LocalDate) | siguiente (1 + el mayor num_turno de esa fecha; 1 si no hay) | HU-09 | entregada |
| SQL_TURNO_INSERTAR | TurnoDAO.insertar | Crea el turno en espera con la hora actual como hora_asignacion | 1) id paciente 2) id médico 3) id tipo de consulta 4) fecha (LocalDate) 5) num_turno (int) | Filas afectadas: 1 | HU-09 | entregada |
| SQL_TURNO_LISTAR_DIA | TurnoDAO.delDia | Turnos de un día, ordenados por número | 1) fecha (LocalDate) | id_turno, num_turno, paciente, medico, tipo_consulta, hora_asignacion, estado | HU-09 | entregada |
| SQL_TURNO_ATENDER | TurnoDAO.atender | Pasa el turno a atendido, solo si está en espera | 1) id del turno (int) | Filas afectadas: 1 o 0 | HU-09 caso 3 | entregada |
| SQL_ATENCION_INSERTAR_TURNO | AtencionDAO.insertarDesdeTurno | Crea la atención de ese turno con la hora actual como hora_inicio | 1) id del turno (int) | Filas afectadas: 1 | HU-09 caso 3 | entregada |
| SQL_TURNO_CANCELAR | TurnoDAO.cancelar | Pasa el turno a cancelado, solo si está en espera | 1) id del turno (int) | Filas afectadas: 1 o 0 | HU-09 | entregada |
| SQL_ATENCION_ABIERTAS | AtencionDAO.abiertas | Atenciones de hoy (fecha de su cita o de su turno) que todavía no tienen factura, ordenadas por hora_inicio | ninguno | id_atencion, id_paciente, paciente, categoria, id_tipo_consulta, tipo_consulta, medico, hora_inicio, hora_fin, origen ('cita' o 'turno') | HU-10, HU-11 | entregada |
| SQL_ATENCION_CARGOS | AtencionDAO.cargos | Servicios cargados a una atención, en orden de fecha_hora | 1) id de la atención (int) | id_cargo, servicio, cantidad, precio_aplicado | HU-10 | entregada |
| SQL_ATENCION_HORA_FIN | AtencionDAO.horaFin | La hora de fin de la atención (para saber si sigue abierta) | 1) id de la atención (int) | hora_fin | HU-10 | entregada |
| SQL_CARGO_INSERTAR | AtencionDAO.insertarCargo | Carga un servicio con la fecha y hora actuales | 1) id atención 2) id servicio 3) cantidad (int) 4) precio aplicado (BigDecimal) | Filas afectadas: 1 | HU-10 | entregada |
| SQL_ATENCION_REGISTRAR_FIN | AtencionDAO.registrarFin | Guarda la hora de fin, solo si la atención no tiene factura | 1) hora de fin (LocalTime) 2) id de la atención (int) | Filas afectadas: 1 o 0 | HU-11 | entregada |
| SQL_FACTURA_DATOS_COBRO | FacturaDAO.datosCobro | Lo necesario para facturar una atención | 1) id de la atención (int) | hora_fin, facturas, costo_base, porcentaje_descuento, total_cargos, id_cita | HU-11 | entregada |
| SQL_FACTURA_SIGUIENTE_NUMERO | FacturaDAO.siguienteNumero | El número de la factura nueva (Java lo convierte en F-0001) | ninguno | siguiente (1 + la cantidad de facturas que existen) | HU-11 | entregada |
| SQL_FACTURA_INSERTAR | FacturaDAO.insertar | Crea la factura con la fecha de hoy como fecha_emision (Java pide el id_factura generado). **El total no se guarda**: es derivado | 1) id atención 2) num_factura (String) 3) costo_consulta (BigDecimal) 4) porcentaje_descuento (BigDecimal) 5) estado_pago 6) método de pago (o null) 7) fecha de pago (LocalDate o null) | Filas afectadas: 1 | HU-11, HU-12 | entregada |
| SQL_CITA_FINALIZAR | FacturaDAO.finalizarCita | Pasa la cita de en curso a finalizada | 1) id de la cita (int) | Filas afectadas: 1 | HU-11 | entregada |
| SQL_FACTURA_PENDIENTES | FacturaDAO.pendientes | Facturas pendientes (deudas) de un paciente, con su total calculado | 1) id del paciente (int) | id_factura, num_factura, fecha, total | HU-12 | entregada |
| SQL_FACTURA_PAGAR | FacturaDAO.pagar | Pasa a pagada con la fecha de hoy, solo si está pendiente | 1) método de pago (String) 2) id de la factura (int) | Filas afectadas: 1 o 0 | HU-12 | entregada |

## 3. Administración: catálogos, convenios, médicos y usuarios

Los cinco catálogos (especialidad, aseguradora, empresa, tipo de consulta y servicio adicional) usan cuatro consultas cada uno con la misma forma, para que `CatalogoDAO` sirva a los cinco. En vez de `X`, va `ESPECIALIDAD`, `ASEGURADORA`, `EMPRESA`, `TIPO_CONSULTA` o `SERVICIO` (20 consultas en total).

| ID | Va en | Qué hace | Parámetros, en orden | Devuelve (columnas exactas) | HU | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| SQL_X_LISTAR (5) | CatalogoDAO.listar | Todos los registros del catálogo, ordenados por nombre | ninguno | id, nombre, detalle, activo. "detalle" es la descripción (especialidad), el NIT (aseguradora y empresa), el costo_base (tipo de consulta) o el precio_vigente (servicio). En empresa, "nombre" es la razón social | HU-15 | entregada |
| SQL_X_INSERTAR (5) | CatalogoDAO.insertar | Crea el registro activo (Java pide el id generado) | 1) nombre 2) detalle (BigDecimal en tipo de consulta y servicio; String en los demás) | Filas afectadas: 1 | HU-15 | entregada |
| SQL_X_ACTUALIZAR (5) | CatalogoDAO.actualizar | Cambia nombre y detalle. La de tipo de consulta también sirve para "Modificar costos" | 1) nombre 2) detalle 3) id | Filas afectadas: 1 | HU-13, HU-15 | entregada |
| SQL_X_CAMBIAR_ACTIVO (5) | CatalogoDAO.cambiarActivo | Activa o desactiva (un catálogo en uso no se borra) | 1) activo (boolean) 2) id | Filas afectadas: 1 | HU-15 caso 2 | entregada |
| SQL_CONVENIO_LISTAR | ConvenioDAO.listar | Todos los convenios con el nombre de la empresa | ninguno | id_convenio, id_empresa, nombre, empresa, beneficios, fecha_inicio, fecha_fin, activo | HU-03, HU-14 | entregada |
| SQL_CONVENIO_DESCUENTOS | ConvenioDAO.descuentos | Los descuentos de un convenio por tipo de consulta | 1) id del convenio (int) | id_tipo_consulta, tipo_consulta, porcentaje | HU-03, HU-14 | entregada |
| SQL_DESCUENTO_DEL_PACIENTE | ConvenioDAO.descuentoDelPaciente | El porcentaje del convenio del paciente para ese tipo de consulta, solo si el convenio está activo y la fecha está entre fecha_inicio y fecha_fin | 1) id del paciente 2) id del tipo de consulta 3) fecha de hoy (LocalDate) | porcentaje (ninguna fila = sin descuento) | HU-04 | entregada |
| SQL_CONVENIO_INSERTAR | ConvenioDAO.insertar | Crea el convenio activo (Java pide el id_convenio) | 1) id de la empresa 2) nombre 3) beneficios (o null) 4) fecha_inicio 5) fecha_fin | Filas afectadas: 1 | HU-14 | entregada |
| SQL_CONVENIO_ACTUALIZAR | ConvenioDAO.actualizar | Cambia los datos del convenio | 1) id de la empresa 2) nombre 3) beneficios 4) fecha_inicio 5) fecha_fin 6) id del convenio | Filas afectadas: 1 | HU-14 | entregada |
| SQL_CONVENIO_BORRAR_DESCUENTOS | ConvenioDAO.reemplazarDescuentos | Borra los descuentos del convenio (luego se insertan los de la pantalla) | 1) id del convenio | Filas afectadas: las que había | HU-14 | entregada |
| SQL_CONVENIO_INSERTAR_DESCUENTO | ConvenioDAO.reemplazarDescuentos | Guarda un descuento (Java la repite por cada tipo de consulta) | 1) id del convenio 2) id del tipo de consulta 3) porcentaje (BigDecimal) | Filas afectadas: 1 | HU-14 | entregada |
| SQL_MEDICO_LISTAR | MedicoDAO.listar | Todos los médicos con sus especialidades en un solo texto | ninguno | id_persona, nombre_completo, registro_medico, especialidades (nombres separados por coma), activo | HU-16 | entregada |
| SQL_MEDICO_DATOS | MedicoDAO.datos | Los datos de un médico para el formulario | 1) id del médico (int) | tipo_documento, num_documento, primer_nombre, segundo_nombre, primer_apellido, segundo_apellido, registro_medico, anios_experiencia, id_supervisor | HU-16 | entregada |
| SQL_MEDICO_ESPECIALIDADES | MedicoDAO.especialidades | Las especialidades de un médico | 1) id del médico | id_especialidad | HU-16 | entregada |
| SQL_MEDICO_HORARIOS | MedicoDAO.horarios | El horario semanal de un médico, por día y hora | 1) id del médico | dia_semana, hora_inicio, hora_fin | HU-16 | entregada |
| SQL_EMPLEADO_INSERTAR | MedicoDAO.insertarEmpleado | Crea el empleado activo con la fecha de hoy como fecha_contratacion y sin salario | 1) id_persona | Filas afectadas: 1 | HU-16 | entregada |
| SQL_MEDICO_INSERTAR | MedicoDAO.insertar | Crea el médico | 1) id_persona 2) registro_medico 3) anios_experiencia (int) 4) id del supervisor (int o null) | Filas afectadas: 1 | HU-16 | entregada |
| SQL_PERSONA_ACTUALIZAR_BASICOS | PersonaDAO.actualizarBasicos | Corrige documento y nombre del médico | 1) tipo_documento 2) num_documento 3) primer_nombre 4) segundo_nombre 5) primer_apellido 6) segundo_apellido 7) id_persona | Filas afectadas: 1 | HU-16 | entregada |
| SQL_MEDICO_ACTUALIZAR | MedicoDAO.actualizar | Cambia los datos del médico | 1) registro_medico 2) anios_experiencia 3) id del supervisor (o null) 4) id_persona | Filas afectadas: 1 | HU-16 | entregada |
| SQL_MEDICO_BORRAR_ESPECIALIDADES / SQL_MEDICO_INSERTAR_ESPECIALIDAD | MedicoDAO.reemplazarEspecialidades | Borra las especialidades del médico y guarda las de la pantalla (la segunda se repite por cada una) | Borrar: 1) id del médico · Insertar: 1) id del médico 2) id de la especialidad | Filas afectadas | HU-16 | entregada |
| SQL_MEDICO_BORRAR_HORARIOS / SQL_MEDICO_INSERTAR_HORARIO | MedicoDAO.reemplazarHorarios | Igual con el horario | Borrar: 1) id del médico · Insertar: 1) id del médico 2) dia_semana (1 a 7) 3) hora_inicio 4) hora_fin | Filas afectadas | HU-16 | entregada |
| SQL_MEDICO_CITAS_FUTURAS | MedicoDAO.citasFuturas | Citas programadas del médico desde hoy (Java cuenta cuáles quedan por fuera del horario nuevo) | 1) id del médico 2) fecha de hoy (LocalDate) | fecha, hora_programada | HU-16 caso 2 | entregada |
| SQL_EMPLEADO_CAMBIAR_ACTIVO | MedicoDAO.cambiarActivo | Activa o desactiva al médico (un médico no se borra) | 1) activo (boolean) 2) id_persona | Filas afectadas: 1 | HU-16 caso 3 | entregada |
| SQL_MEDICO_HORARIO_DIA | MedicoDAO.horarioDelDia | Franjas de ese día de los médicos activos de la especialidad (Java las parte en bloques de 30 minutos) | 1) id de la especialidad 2) dia_semana (int, 1 a 7) | id_medico, medico, hora_inicio, hora_fin | HU-02 | entregada |
| SQL_MEDICO_HORAS_OCUPADAS | MedicoDAO.horasOcupadas | Horas ya tomadas ese día (citas programadas o en curso) | 1) fecha (LocalDate) | id_medico, hora_programada | HU-02, HU-06 | entregada |
| SQL_USUARIO_LISTAR | UsuarioDAO.listar | Todos los usuarios con el nombre del empleado | ninguno | id_usuario, nombre_usuario, empleado, rol, activo | HU-17 | entregada |
| SQL_USUARIO_EMPLEADOS_SIN_USUARIO | UsuarioDAO.empleadosSinUsuario | Empleados activos que no son médicos y no tienen usuario | ninguno | id_persona, nombre_completo, tipo_documento, num_documento | HU-17 caso 1 | entregada |
| SQL_USUARIO_INSERTAR | UsuarioDAO.insertar | Crea el usuario activo (Java pide el id_usuario). **Corrección Entrega 1 (obs. 4):** guarda el rol | 1) id_persona 2) nombre_usuario 3) contrasena_hash 4) rol | Filas afectadas: 1 | HU-17 | entregada |
| SQL_USUARIO_CAMBIAR_ACTIVO | UsuarioDAO.cambiarActivo | Activa o desactiva un usuario | 1) activo (boolean) 2) id_usuario | Filas afectadas: 1 | HU-17 | entregada |

## 4. Reportes de dirección

| ID | Va en | Qué hace | Parámetros, en orden | Devuelve (columnas exactas) | HU | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| SQL_REP_CANCELACION | ReporteDAO.consultar | Porcentaje de citas canceladas y de no asistencia en un periodo | 1) desde (LocalDate) 2) hasta (LocalDate) 3) id de la especialidad (int, o null = todas) | Columnas con alias legibles: la pantalla las muestra tal cual (" ($)" = pesos, " (%)" = porcentaje) | HU-23 | entregada |
| SQL_REP_SERVICIOS, SQL_REP_CITAS_PACIENTE, SQL_REP_INGRESOS, SQL_REP_OCUPACION, SQL_REP_MAS_SOLICITADOS, SQL_REP_DEUDAS | ReporteDAO.consultar | Los demás reportes de dirección | Ver la ficha de cada uno en ReporteDAO | Columnas con alias legibles: la pantalla las muestra tal cual | HU-18 a HU-22, HU-24 | entregada |
