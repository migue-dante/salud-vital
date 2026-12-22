-- =====================================================================
-- Salud Vital · Consultas de la aplicación y reportes
-- Cada consulta está pegada TAL CUAL en la constante del DAO que dice
-- "Va en" (allá sin el punto y coma del final, que JDBC no necesita).
-- Si se cambia aquí, se cambia allá (y al revés).
--
-- Encabezado de cada consulta (mismo ID que bd/CATALOGO.md):
--   ID, Va en, Parámetros (en orden), Devuelve (columnas exactas que lee
--   Java), Cómo funciona (lo que hay que saber explicar en la sustentación).
--
-- Los ? son los parámetros de la sentencia preparada (PreparedStatement):
-- Java los llena con setInt, setString, setObject... en el orden en que
-- aparecen. El valor viaja aparte del texto del SQL, así que nunca se
-- puede "inyectar" SQL escribiendo algo raro en un campo de la pantalla.
-- Para probar una consulta en pgAdmin, cambiar cada ? por un valor:
--   WHERE fecha = ?   ->   WHERE fecha = CURRENT_DATE
--
-- Funciones de PostgreSQL que se repiten:
--   CURRENT_DATE        la fecha de hoy (DATE).
--   LOCALTIME(0)        la hora actual sin segundos fraccionarios (TIME).
--   LOCALTIMESTAMP(0)   fecha y hora actuales (TIMESTAMP).
--   CONCAT_WS(' ', ...) une textos con espacio y salta los NULL (para el
--                       nombre completo: si no hay segundo nombre no queda
--                       "Ana  Torres" con dos espacios).
--   COALESCE(a, b)      el primero que no sea NULL (COALESCE(SUM(x), 0):
--                       si no hay filas, SUM da NULL y se muestra 0).
--   CAST(? AS DATE)     le dice a PostgreSQL de qué tipo es el parámetro.
--
-- Reglas que siguen los UPDATE de estados: el WHERE pide el estado
-- anterior ("AND estado = 'programada'"). Si otra persona ya cambió la
-- cita, el UPDATE no encuentra la fila y devuelve 0 filas afectadas; Java
-- lee ese 0 y muestra "la cita ya no estaba programada". Así no hace falta
-- leer primero y actualizar después.
--
-- Probadas: 18/12/2026 en PostgreSQL 16 con 01_ddl.sql + 04_vistas.sql +
-- 02_datos_prueba.sql, desde la aplicación (DATOS_DE_MENTIRA = false).
-- =====================================================================


-- =====================================================================
-- 1. LOGIN, PACIENTES Y CITAS
-- =====================================================================

-- ID: SQL_USUARIO_LOGIN
-- Va en: UsuarioDAO.buscarParaLogin
-- Parámetros: 1) nombre de usuario (String)
-- Devuelve: id_usuario, id_persona, contrasena_hash, activo, rol
-- Cómo funciona: busca por nombre_usuario (es UNIQUE, así que da 0 o 1
--   fila). La clave NO se compara en SQL: Java recalcula el hash PBKDF2
--   con la sal guardada y lo compara. "activo" sale verdadero solo si el
--   usuario Y el empleado están activos (AND de dos BOOLEAN).
SELECT u.id_usuario,
       u.id_persona,
       u.contrasena_hash,
       u.activo AND e.activo AS activo,
       u.rol
FROM usuario u
JOIN empleado e ON e.id_persona = u.id_persona
WHERE u.nombre_usuario = ?;

-- ID: SQL_PACIENTE_BUSCAR
-- Va en: PacienteDAO.buscar
-- Parámetros: 1) texto (String; Java le pone % antes y después)
-- Devuelve: id_persona, num_documento, nombre_completo, categoria
-- Cómo funciona: arma un solo texto con documento y nombre completo y lo
--   compara con ILIKE (LIKE sin distinguir mayúsculas). Con '%torres%'
--   encuentra a los tres Torres; con '%9451%', a Carlos por su documento.
--   Así un solo parámetro sirve para buscar por documento o por nombre.
SELECT pa.id_persona,
       pe.num_documento,
       CONCAT_WS(' ', pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) AS nombre_completo,
       pa.categoria
FROM paciente pa
JOIN persona pe ON pe.id_persona = pa.id_persona
WHERE CONCAT_WS(' ', pe.num_documento, pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) ILIKE ?
ORDER BY pe.primer_apellido, pe.primer_nombre;

-- ID: SQL_PACIENTE_POR_DOCUMENTO
-- Va en: PacienteDAO.porDocumento
-- Parámetros: 1) número de documento exacto (String)
-- Devuelve: id_persona, num_documento, nombre_completo, categoria
-- Cómo funciona: el JOIN con paciente hace que un empleado que no es
--   paciente no salga (0 filas = "no es paciente").
SELECT pa.id_persona,
       pe.num_documento,
       CONCAT_WS(' ', pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) AS nombre_completo,
       pa.categoria
FROM paciente pa
JOIN persona pe ON pe.id_persona = pa.id_persona
WHERE pe.num_documento = ?;

-- ID: SQL_PERSONA_POR_DOCUMENTO
-- Va en: PersonaDAO.idPorDocumento
-- Parámetros: 1) número de documento (String)
-- Devuelve: id_persona
-- Cómo funciona: busca en el supertipo, sea paciente, empleado o los dos.
--   Si un empleado llega como paciente se reusa su fila (HU-05 caso 4).
SELECT id_persona
FROM persona
WHERE num_documento = ?;

-- ID: SQL_PACIENTE_EXISTE
-- Va en: PacienteDAO.existe
-- Parámetros: 1) id_persona (int)
-- Devuelve: cantidad (0 o 1, porque id_persona es la llave de paciente)
SELECT COUNT(*) AS cantidad
FROM paciente
WHERE id_persona = ?;

-- ID: SQL_PERSONA_INSERTAR
-- Va en: PersonaDAO.insertar (paso 1 de registrar paciente o médico)
-- Parámetros: 1) tipo_documento 2) num_documento 3) primer_nombre
--   4) segundo_nombre 5) primer_apellido 6) segundo_apellido
--   7) fecha_nacimiento 8) sexo 9) email 10) calle 11) barrio 12) ciudad
-- Devuelve: filas afectadas (1). El id_persona lo genera IDENTITY y Java
--   lo pide con getGeneratedKeys.
-- Cómo funciona: no se escribe id_persona (GENERATED ALWAYS no lo deja).
--   Si el documento ya existe, uq_persona_documento lo rechaza y Java
--   muestra "Ya existe una persona con ese documento".
INSERT INTO persona (tipo_documento, num_documento, primer_nombre, segundo_nombre, primer_apellido,
                     segundo_apellido, fecha_nacimiento, sexo, email, calle, barrio, ciudad)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);

-- ID: SQL_PERSONA_INSERTAR_TELEFONO
-- Va en: PersonaDAO.insertarTelefonos (Java la repite por cada teléfono
--   con addBatch: todos viajan juntos a la base)
-- Parámetros: 1) id_persona (int) 2) teléfono (String)
INSERT INTO telefono_persona (id_persona, telefono)
VALUES (?, ?);

-- ID: SQL_PACIENTE_INSERTAR
-- Va en: PacienteDAO.insertar (paso 2 de registrar paciente)
-- Parámetros: 1) id_persona 2) categoria 3) id del codeudor (o null)
-- Cómo funciona: fecha_registro la pone la base con CURRENT_DATE.
INSERT INTO paciente (id_persona, categoria, fecha_registro, id_codeudor)
VALUES (?, ?, CURRENT_DATE, ?);

-- ID: SQL_PACIENTE_INSERTAR_AFILIADO
-- Va en: PacienteDAO.insertarAfiliado (paso 3, solo si es afiliado)
-- Parámetros: 1) id_persona 2) id_aseguradora 3) num_afiliacion
--   4) fecha_afiliacion (LocalDate)
INSERT INTO paciente_afiliado (id_persona, id_aseguradora, num_afiliacion, fecha_afiliacion)
VALUES (?, ?, ?, ?);

-- ID: SQL_PACIENTE_INSERTAR_CONVENIO
-- Va en: PacienteDAO.insertarConvenio (paso 3, solo si es de convenio)
-- Parámetros: 1) id_persona 2) id_convenio
INSERT INTO paciente_convenio (id_persona, id_convenio)
VALUES (?, ?);

-- ID: SQL_PACIENTE_CARGAR
-- Va en: PacienteDAO.cargar (abrir un paciente para editarlo)
-- Parámetros: 1) id_persona (int)
-- Devuelve: los datos de persona, categoria, id_codeudor, id_aseguradora,
--   num_afiliacion, fecha_afiliacion, id_convenio
-- Cómo funciona: un paciente está en una sola subtabla (o en ninguna, si es
--   particular). Con LEFT JOIN la fila sale siempre y las columnas de la
--   subtabla que no le toca llegan en NULL. Con JOIN normal no saldría.
SELECT pe.tipo_documento,
       pe.num_documento,
       pe.primer_nombre,
       pe.segundo_nombre,
       pe.primer_apellido,
       pe.segundo_apellido,
       pe.fecha_nacimiento,
       pe.sexo,
       pe.email,
       pe.calle,
       pe.barrio,
       pe.ciudad,
       pa.categoria,
       pa.id_codeudor,
       af.id_aseguradora,
       af.num_afiliacion,
       af.fecha_afiliacion,
       co.id_convenio
FROM paciente pa
JOIN persona pe ON pe.id_persona = pa.id_persona
LEFT JOIN paciente_afiliado af ON af.id_persona = pa.id_persona
LEFT JOIN paciente_convenio co ON co.id_persona = pa.id_persona
WHERE pa.id_persona = ?;

-- ID: SQL_PACIENTE_POR_ID
-- Va en: PacienteDAO.porId (mostrar el codeudor del paciente que se edita)
-- Parámetros: 1) id_persona (int)
-- Devuelve: id_persona, num_documento, nombre_completo, categoria
SELECT pa.id_persona,
       pe.num_documento,
       CONCAT_WS(' ', pe.primer_nombre, pe.segundo_nombre, pe.primer_apellido, pe.segundo_apellido) AS nombre_completo,
       pa.categoria
FROM paciente pa
JOIN persona pe ON pe.id_persona = pa.id_persona
WHERE pa.id_persona = ?;

-- ID: SQL_PERSONA_TELEFONOS
-- Va en: PersonaDAO.telefonos
-- Parámetros: 1) id_persona (int)
-- Devuelve: telefono (una fila por cada uno: es el atributo multivaluado)
SELECT telefono
FROM telefono_persona
WHERE id_persona = ?
ORDER BY telefono;

-- ID: SQL_PERSONA_ACTUALIZAR
-- Va en: PersonaDAO.actualizar (paso 1 de editar paciente)
-- Parámetros: 1) tipo_documento 2) num_documento 3) primer_nombre
--   4) segundo_nombre 5) primer_apellido 6) segundo_apellido
--   7) fecha_nacimiento 8) sexo 9) email 10) calle 11) barrio 12) ciudad
--   13) id_persona
-- Cómo funciona: cambia todas las columnas menos la llave. El WHERE por
--   id_persona es lo que evita cambiarles los datos a todas las personas.
UPDATE persona
SET tipo_documento = ?,
    num_documento = ?,
    primer_nombre = ?,
    segundo_nombre = ?,
    primer_apellido = ?,
    segundo_apellido = ?,
    fecha_nacimiento = ?,
    sexo = ?,
    email = ?,
    calle = ?,
    barrio = ?,
    ciudad = ?
WHERE id_persona = ?;

-- ID: SQL_PERSONA_BORRAR_TELEFONOS
-- Va en: PersonaDAO.reemplazarTelefonos (paso 2 de editar paciente)
-- Parámetros: 1) id_persona (int)
-- Cómo funciona: se borran los teléfonos y se vuelven a guardar los del
--   formulario con SQL_PERSONA_INSERTAR_TELEFONO, en la misma transacción.
DELETE FROM telefono_persona
WHERE id_persona = ?;

-- ID: SQL_PACIENTE_ACTUALIZAR
-- Va en: PacienteDAO.actualizar (paso 3 de editar paciente)
-- Parámetros: 1) categoria 2) id del codeudor (o null) 3) id_persona
-- Cómo funciona: fecha_registro no se toca. Si la categoría cambia, los dos
--   DELETE que siguen quitan la subtabla vieja y luego se inserta la nueva.
--   Las facturas ya emitidas no cambian: guardan su propio descuento.
UPDATE paciente
SET categoria = ?,
    id_codeudor = ?
WHERE id_persona = ?;

-- ID: SQL_PACIENTE_BORRAR_AFILIADO
-- Va en: PacienteDAO.borrarSubtipo (paso 4 de editar paciente)
-- Parámetros: 1) id_persona
DELETE FROM paciente_afiliado
WHERE id_persona = ?;

-- ID: SQL_PACIENTE_BORRAR_CONVENIO
-- Va en: PacienteDAO.borrarSubtipo (paso 4 de editar paciente)
-- Parámetros: 1) id_persona
-- Cómo funciona: si no estaba en esa subtabla borra 0 filas y no pasa nada.
DELETE FROM paciente_convenio
WHERE id_persona = ?;

-- ID: SQL_CITA_CHOQUE
-- Va en: CitaDAO.existeChoque (paso 1 de agendar, dentro de la transacción)
-- Parámetros: 1) id del médico 2) fecha (LocalDate) 3) hora (LocalTime)
-- Devuelve: cantidad
-- Cómo funciona: cuenta las citas ACTIVAS (programada o en curso) del
--   médico a esa fecha y hora. Una cancelada no cuenta: la hora queda
--   libre. Es la misma condición del índice uq_cita_medico_activa.
SELECT COUNT(*) AS cantidad
FROM cita
WHERE id_medico = ?
  AND fecha = ?
  AND hora_programada = ?
  AND estado IN ('programada', 'en curso');

-- ID: SQL_CITA_INSERTAR
-- Va en: CitaDAO.insertar (paso 2 de agendar)
-- Parámetros: 1) id paciente 2) id médico 3) id tipo de consulta
--   4) fecha (LocalDate) 5) hora (LocalTime)
-- Cómo funciona: el estado inicial y la fecha de creación los pone la
--   consulta, no Java. Corrección 5: ya no guarda la recepcionista.
INSERT INTO cita (id_paciente, id_medico, id_tipo_consulta, fecha, hora_programada, estado, fecha_creacion)
VALUES (?, ?, ?, ?, ?, 'programada', LOCALTIMESTAMP(0));

-- ID: SQL_FACTURA_DEUDA_TOTAL
-- Va en: FacturaDAO.deudaTotal (alerta de deuda al agendar, HU-06 caso 3)
-- Parámetros: 1) id del paciente (int)
-- Devuelve: deuda
-- Cómo funciona: suma el total (derivado) de las facturas pendientes del
--   paciente usando la vista v_factura_total. Sin deudas, SUM da NULL y
--   COALESCE lo vuelve 0.
SELECT COALESCE(SUM(total), 0) AS deuda
FROM v_factura_total
WHERE id_paciente = ?
  AND estado_pago = 'pendiente';

-- ID: SQL_CITA_LISTAR_DIA
-- Va en: CitaDAO.delDia
-- Parámetros: 1) fecha (LocalDate)
-- Devuelve: id_cita, hora_programada, paciente, medico, tipo_consulta, estado
-- Cómo funciona: la vista v_citas_detalle ya trae los nombres (JOIN con
--   persona dos veces y con tipo_consulta).
SELECT id_cita,
       hora_programada,
       paciente,
       medico,
       tipo_consulta,
       estado
FROM v_citas_detalle
WHERE fecha = ?
ORDER BY hora_programada, medico;

-- ID: SQL_CITA_CANCELAR
-- Va en: CitaDAO.cancelar (HU-07)
-- Parámetros: 1) motivo (String) 2) id de la cita (int)
-- Devuelve: filas afectadas (1 = cancelada; 0 = ya no estaba programada)
-- Cómo funciona: el CHECK ck_cita_cancelacion exige fecha y motivo
--   cuando el estado es 'cancelada'; esta consulta llena los tres juntos.
UPDATE cita
SET estado = 'cancelada',
    fecha_cancelacion = LOCALTIMESTAMP(0),
    motivo_cancelacion = ?
WHERE id_cita = ?
  AND estado = 'programada';

-- ID: SQL_CITA_LLEGADA
-- Va en: CitaDAO.registrarLlegada (paso 1 de registrar la llegada, HU-08)
-- Parámetros: 1) id de la cita (int)
-- Devuelve: filas afectadas (1 o 0)
-- Cómo funciona: el enunciado pide "verificar su reserva y actualizar el
--   estado a en curso": el WHERE verifica (que exista y esté programada)
--   y el SET actualiza, en una sola sentencia.
UPDATE cita
SET estado = 'en curso',
    hora_llegada = LOCALTIME(0)
WHERE id_cita = ?
  AND estado = 'programada';

-- ID: SQL_ATENCION_INSERTAR_CITA
-- Va en: AtencionDAO.insertarDesdeCita (paso 2 de registrar la llegada;
--   va en la misma transacción que SQL_CITA_LLEGADA: o pasan los dos o
--   ninguno)
-- Parámetros: 1) id de la cita (int)
-- Cómo funciona: id_turno queda NULL (ck_atencion_origen: viene de una
--   cita o de un turno). Si la cita ya tenía atención, uq_atencion_cita
--   lo rechaza.
INSERT INTO atencion (id_cita, hora_inicio)
VALUES (?, LOCALTIME(0));

-- ID: SQL_CITA_NO_ASISTIO
-- Va en: CitaDAO.marcarNoAsistio (HU-08 caso 3)
-- Parámetros: 1) id de la cita (int)
UPDATE cita
SET estado = 'no asistio'
WHERE id_cita = ?
  AND estado = 'programada';


-- =====================================================================
-- 2. TURNOS, ATENCIÓN Y CAJA
-- =====================================================================

-- ID: SQL_TURNO_MEDICO_LIBRE
-- Va en: TurnoDAO.medicoLibre (HU-09: paciente sin cita)
-- Parámetros: 1) id de la especialidad 2) día de la semana (1 = lunes)
--   3) hora actual (LocalTime)
-- Devuelve: id_medico, medico (Java toma el primero)
-- Cómo funciona: tres condiciones sobre cada médico de la especialidad:
--   a) activo;
--   b) tiene una franja ese día que cubre la hora (BETWEEN incluye los
--      dos extremos);
--   c) NOT EXISTS: no tiene hoy una atención abierta (sin hora_fin).
--   Si quedan varios, primero el que tiene menos turnos en espera hoy
--   (la subconsulta del ORDER BY), para repartir los pacientes.
SELECT vm.id_medico,
       vm.medico
FROM v_medicos_especialidad vm
JOIN horario_medico h ON h.id_medico = vm.id_medico
WHERE vm.id_especialidad = ?
  AND vm.activo
  AND h.dia_semana = ?
  AND CAST(? AS TIME) BETWEEN h.hora_inicio AND h.hora_fin
  AND NOT EXISTS (
        SELECT 1
        FROM v_atencion_detalle va
        WHERE va.id_medico = vm.id_medico
          AND va.fecha = CURRENT_DATE
          AND va.hora_fin IS NULL)
ORDER BY (SELECT COUNT(*)
          FROM turno t
          WHERE t.id_medico = vm.id_medico
            AND t.fecha = CURRENT_DATE
            AND t.estado = 'en espera'),
         vm.medico;

-- ID: SQL_TURNO_SIGUIENTE_NUMERO
-- Va en: TurnoDAO.siguienteNumero (paso 1 de asignar turno)
-- Parámetros: 1) fecha (LocalDate)
-- Devuelve: siguiente
-- Cómo funciona: el mayor número del día + 1. El primer turno del día no
--   tiene "mayor", MAX da NULL y COALESCE lo vuelve 0, así que da 1.
--   Si dos recepcionistas asignan al mismo tiempo y sacan el mismo número,
--   uq_turno_numero (fecha, num_turno) rechaza al segundo.
SELECT COALESCE(MAX(num_turno), 0) + 1 AS siguiente
FROM turno
WHERE fecha = ?;

-- ID: SQL_TURNO_INSERTAR
-- Va en: TurnoDAO.insertar (paso 2 de asignar turno)
-- Parámetros: 1) id paciente 2) id médico 3) id tipo de consulta
--   4) fecha (LocalDate) 5) num_turno (int)
INSERT INTO turno (id_paciente, id_medico, id_tipo_consulta, fecha, num_turno, hora_asignacion, estado)
VALUES (?, ?, ?, ?, ?, LOCALTIME(0), 'en espera');

-- ID: SQL_TURNO_LISTAR_DIA
-- Va en: TurnoDAO.delDia
-- Parámetros: 1) fecha (LocalDate)
-- Devuelve: id_turno, num_turno, paciente, medico, tipo_consulta,
--   hora_asignacion, estado
-- Cómo funciona: persona entra dos veces con alias distintos: pp para el
--   paciente y pm para el médico.
SELECT t.id_turno,
       t.num_turno,
       CONCAT_WS(' ', pp.primer_nombre, pp.segundo_nombre, pp.primer_apellido, pp.segundo_apellido) AS paciente,
       CONCAT_WS(' ', pm.primer_nombre, pm.segundo_nombre, pm.primer_apellido, pm.segundo_apellido) AS medico,
       tc.nombre AS tipo_consulta,
       t.hora_asignacion,
       t.estado
FROM turno t
JOIN persona pp ON pp.id_persona = t.id_paciente
JOIN persona pm ON pm.id_persona = t.id_medico
JOIN tipo_consulta tc ON tc.id_tipo_consulta = t.id_tipo_consulta
WHERE t.fecha = ?
ORDER BY t.num_turno;

-- ID: SQL_TURNO_ATENDER
-- Va en: TurnoDAO.atender (paso 1 de pasar el turno a consulta)
-- Parámetros: 1) id del turno (int)
UPDATE turno
SET estado = 'atendido'
WHERE id_turno = ?
  AND estado = 'en espera';

-- ID: SQL_ATENCION_INSERTAR_TURNO
-- Va en: AtencionDAO.insertarDesdeTurno (paso 2, misma transacción)
-- Parámetros: 1) id del turno (int)
INSERT INTO atencion (id_turno, hora_inicio)
VALUES (?, LOCALTIME(0));

-- ID: SQL_TURNO_CANCELAR
-- Va en: TurnoDAO.cancelar
-- Parámetros: 1) id del turno (int)
UPDATE turno
SET estado = 'cancelado'
WHERE id_turno = ?
  AND estado = 'en espera';

-- ID: SQL_ATENCION_ABIERTAS
-- Va en: AtencionDAO.abiertas (pantalla "Atención y caja")
-- Parámetros: ninguno
-- Devuelve: id_atencion, id_paciente, paciente, categoria, id_tipo_consulta,
--   tipo_consulta, medico, hora_inicio, hora_fin, origen
-- Cómo funciona: las atenciones de hoy (la fecha sale de su cita o su
--   turno, por eso se usa v_atencion_detalle) que todavía no tienen
--   factura (NOT EXISTS). Una con hora_fin ya terminó y está lista para
--   cobrar; una sin hora_fin sigue en consulta.
SELECT va.id_atencion,
       va.id_paciente,
       CONCAT_WS(' ', pp.primer_nombre, pp.segundo_nombre, pp.primer_apellido, pp.segundo_apellido) AS paciente,
       pa.categoria,
       va.id_tipo_consulta,
       tc.nombre AS tipo_consulta,
       CONCAT_WS(' ', pm.primer_nombre, pm.segundo_nombre, pm.primer_apellido, pm.segundo_apellido) AS medico,
       va.hora_inicio,
       va.hora_fin,
       va.origen
FROM v_atencion_detalle va
JOIN paciente pa ON pa.id_persona = va.id_paciente
JOIN persona pp ON pp.id_persona = va.id_paciente
JOIN persona pm ON pm.id_persona = va.id_medico
JOIN tipo_consulta tc ON tc.id_tipo_consulta = va.id_tipo_consulta
WHERE va.fecha = CURRENT_DATE
  AND NOT EXISTS (
        SELECT 1
        FROM factura f
        WHERE f.id_atencion = va.id_atencion)
ORDER BY va.hora_inicio;

-- ID: SQL_ATENCION_CARGOS
-- Va en: AtencionDAO.cargos
-- Parámetros: 1) id de la atención (int)
-- Devuelve: id_cargo, servicio, cantidad, precio_aplicado
SELECT cg.id_cargo,
       s.nombre AS servicio,
       cg.cantidad,
       cg.precio_aplicado
FROM cargo cg
JOIN servicio_adicional s ON s.id_servicio = cg.id_servicio
WHERE cg.id_atencion = ?
ORDER BY cg.fecha_hora, cg.id_cargo;

-- ID: SQL_ATENCION_HORA_FIN
-- Va en: AtencionDAO.horaFin (paso 1 de cargar un servicio, HU-10)
-- Parámetros: 1) id de la atención (int)
-- Devuelve: hora_fin (NULL = sigue abierta)
-- Cómo funciona: FOR UPDATE bloquea esa fila de atencion hasta el COMMIT
--   o ROLLBACK de la transacción. Si en otra caja alguien está cerrando la
--   misma atención, una de las dos espera a la otra: así no se carga un
--   servicio a una atención que se cerró un instante antes.
SELECT hora_fin
FROM atencion
WHERE id_atencion = ?
FOR UPDATE;

-- ID: SQL_CARGO_INSERTAR
-- Va en: AtencionDAO.insertarCargo (paso 2 de cargar un servicio)
-- Parámetros: 1) id atención 2) id servicio 3) cantidad (int)
--   4) precio aplicado (BigDecimal: el precio vigente que mostró la pantalla)
-- Cómo funciona: el enunciado pide cargar "con fecha y hora": las pone
--   LOCALTIMESTAMP(0). El precio queda congelado en precio_aplicado.
INSERT INTO cargo (id_atencion, id_servicio, fecha_hora, cantidad, precio_aplicado)
VALUES (?, ?, LOCALTIMESTAMP(0), ?, ?);

-- ID: SQL_ATENCION_REGISTRAR_FIN
-- Va en: AtencionDAO.registrarFin (HU-25)
-- Parámetros: 1) hora de fin (LocalTime) 2) id de la atención (int)
-- Devuelve: filas afectadas (0 si ya tiene factura)
-- Cómo funciona: dentro del NOT EXISTS, "atencion.id_atencion" es la fila
--   que se está actualizando (subconsulta correlacionada). Si la hora de
--   fin es anterior a la de inicio, ck_atencion_horas la rechaza.
UPDATE atencion
SET hora_fin = ?
WHERE id_atencion = ?
  AND NOT EXISTS (
        SELECT 1
        FROM factura f
        WHERE f.id_atencion = atencion.id_atencion);

-- ID: SQL_FACTURA_DATOS_COBRO
-- Va en: FacturaDAO.datosCobro (paso 1 de facturar, HU-11)
-- Parámetros: 1) id de la atención (int)
-- Devuelve: hora_fin, facturas, costo_base, porcentaje_descuento,
--   total_cargos, id_cita
-- Cómo funciona: una fila con todo lo que Java necesita para validar y
--   calcular, armada con subconsultas en el SELECT:
--   - facturas: cuántas facturas tiene ya (si es 1, no se factura otra vez).
--   - porcentaje_descuento: el del convenio del paciente para ese tipo de
--     consulta, solo si el convenio está activo y hoy está entre sus
--     fechas (vigente). Si no hay, la subconsulta no da filas y COALESCE
--     pone 0.
--   - total_cargos: suma de cantidad * precio_aplicado (0 si no hay).
SELECT va.hora_fin,
       (SELECT COUNT(*)
        FROM factura f
        WHERE f.id_atencion = va.id_atencion) AS facturas,
       tc.costo_base,
       COALESCE((SELECT cd.porcentaje
                 FROM paciente_convenio pc
                 JOIN convenio co ON co.id_convenio = pc.id_convenio
                 JOIN convenio_descuento cd ON cd.id_convenio = pc.id_convenio
                 WHERE pc.id_persona = va.id_paciente
                   AND cd.id_tipo_consulta = va.id_tipo_consulta
                   AND co.activo
                   AND CURRENT_DATE BETWEEN co.fecha_inicio AND co.fecha_fin), 0) AS porcentaje_descuento,
       (SELECT COALESCE(SUM(cg.cantidad * cg.precio_aplicado), 0)
        FROM cargo cg
        WHERE cg.id_atencion = va.id_atencion) AS total_cargos,
       va.id_cita
FROM v_atencion_detalle va
JOIN tipo_consulta tc ON tc.id_tipo_consulta = va.id_tipo_consulta
WHERE va.id_atencion = ?;

-- ID: SQL_FACTURA_SIGUIENTE_NUMERO
-- Va en: FacturaDAO.siguienteNumero (paso 2 de facturar; Java lo vuelve
--   F-0001, F-0002...)
-- Parámetros: ninguno
-- Devuelve: siguiente
-- Cómo funciona: las facturas nunca se borran, así que la cantidad + 1 es
--   el número siguiente. uq_factura_numero impide que se repita.
SELECT COUNT(*) + 1 AS siguiente
FROM factura;

-- ID: SQL_FACTURA_INSERTAR
-- Va en: FacturaDAO.insertar (paso 3 de facturar)
-- Parámetros: 1) id atención 2) num_factura 3) costo_consulta
--   4) porcentaje_descuento 5) estado_pago ('pagada' o 'pendiente')
--   6) método de pago (o null) 7) fecha de pago (o null)
-- Cómo funciona: el total NO se guarda (derivado). Si queda pendiente, el
--   método y la fecha de pago van en NULL (ck_factura_pago lo exige). Una
--   factura pendiente ES la deuda del paciente (HU-12).
INSERT INTO factura (id_atencion, num_factura, fecha_emision, costo_consulta, porcentaje_descuento,
                     estado_pago, metodo_pago, fecha_pago)
VALUES (?, ?, CURRENT_DATE, ?, ?, ?, ?, ?);

-- ID: SQL_CITA_FINALIZAR
-- Va en: FacturaDAO.finalizarCita (paso 4 de facturar, si vino de cita)
-- Parámetros: 1) id de la cita (int)
UPDATE cita
SET estado = 'finalizada'
WHERE id_cita = ?
  AND estado = 'en curso';

-- ID: SQL_FACTURA_PENDIENTES
-- Va en: FacturaDAO.pendientes (pagar deudas, HU-12)
-- Parámetros: 1) id del paciente (int)
-- Devuelve: id_factura, num_factura, fecha, total
SELECT id_factura,
       num_factura,
       fecha_emision AS fecha,
       total
FROM v_factura_total
WHERE id_paciente = ?
  AND estado_pago = 'pendiente'
ORDER BY fecha_emision, num_factura;

-- ID: SQL_FACTURA_PAGAR
-- Va en: FacturaDAO.pagar (HU-12)
-- Parámetros: 1) método de pago (String) 2) id de la factura (int)
-- Devuelve: filas afectadas (0 = ya estaba pagada, HU-12 caso 3)
UPDATE factura
SET estado_pago = 'pagada',
    metodo_pago = ?,
    fecha_pago = CURRENT_DATE
WHERE id_factura = ?
  AND estado_pago = 'pendiente';


-- =====================================================================
-- 3. ADMINISTRACIÓN: CATÁLOGOS, CONVENIOS, MÉDICOS Y USUARIOS
-- Los cinco catálogos usan cuatro consultas con la misma forma. LISTAR
-- renombra las columnas (AS) a id, nombre, detalle, activo para que un
-- solo método de Java (CatalogoDAO.listar) lea los cinco.
-- =====================================================================

-- ID: SQL_ESPECIALIDAD_LISTAR
-- Va en: CatalogoDAO (Catalogo.ESPECIALIDAD)
SELECT id_especialidad AS id,
       nombre,
       descripcion AS detalle,
       activo
FROM especialidad
ORDER BY nombre;

-- ID: SQL_ESPECIALIDAD_INSERTAR
-- Parámetros: 1) nombre 2) descripción (o null)
INSERT INTO especialidad (nombre, descripcion, activo)
VALUES (?, ?, TRUE);

-- ID: SQL_ESPECIALIDAD_ACTUALIZAR
-- Parámetros: 1) nombre 2) descripción 3) id_especialidad
UPDATE especialidad
SET nombre = ?,
    descripcion = ?
WHERE id_especialidad = ?;

-- ID: SQL_ESPECIALIDAD_CAMBIAR_ACTIVO
-- Parámetros: 1) activo (boolean) 2) id_especialidad
-- Cómo funciona: un catálogo en uso no se borra (DELETE fallaría por las
--   llaves foráneas de las citas viejas): se desactiva.
UPDATE especialidad
SET activo = ?
WHERE id_especialidad = ?;

-- ID: SQL_ASEGURADORA_LISTAR
SELECT id_aseguradora AS id,
       nombre,
       nit AS detalle,
       activo
FROM aseguradora
ORDER BY nombre;

-- ID: SQL_ASEGURADORA_INSERTAR
-- Parámetros: 1) nombre 2) nit
INSERT INTO aseguradora (nombre, nit, activo)
VALUES (?, ?, TRUE);

-- ID: SQL_ASEGURADORA_ACTUALIZAR
-- Parámetros: 1) nombre 2) nit 3) id_aseguradora
UPDATE aseguradora
SET nombre = ?,
    nit = ?
WHERE id_aseguradora = ?;

-- ID: SQL_ASEGURADORA_CAMBIAR_ACTIVO
-- Parámetros: 1) activo 2) id_aseguradora
UPDATE aseguradora
SET activo = ?
WHERE id_aseguradora = ?;

-- ID: SQL_EMPRESA_LISTAR
-- Cómo funciona: en pantalla el "nombre" de una empresa es su razón social.
SELECT id_empresa AS id,
       razon_social AS nombre,
       nit AS detalle,
       activo
FROM empresa
ORDER BY razon_social;

-- ID: SQL_EMPRESA_INSERTAR
-- Parámetros: 1) razón social 2) nit
INSERT INTO empresa (razon_social, nit, activo)
VALUES (?, ?, TRUE);

-- ID: SQL_EMPRESA_ACTUALIZAR
-- Parámetros: 1) razón social 2) nit 3) id_empresa
UPDATE empresa
SET razon_social = ?,
    nit = ?
WHERE id_empresa = ?;

-- ID: SQL_EMPRESA_CAMBIAR_ACTIVO
-- Parámetros: 1) activo 2) id_empresa
UPDATE empresa
SET activo = ?
WHERE id_empresa = ?;

-- ID: SQL_TIPO_CONSULTA_LISTAR
SELECT id_tipo_consulta AS id,
       nombre,
       costo_base AS detalle,
       activo
FROM tipo_consulta
ORDER BY nombre;

-- ID: SQL_TIPO_CONSULTA_INSERTAR
-- Parámetros: 1) nombre 2) costo_base (BigDecimal)
INSERT INTO tipo_consulta (nombre, costo_base, activo)
VALUES (?, ?, TRUE);

-- ID: SQL_TIPO_CONSULTA_ACTUALIZAR
-- Va en: CatalogoDAO y también "Modificar costos" (HU-13)
-- Parámetros: 1) nombre 2) costo_base (BigDecimal) 3) id_tipo_consulta
-- Cómo funciona: cambia la tarifa de HOY. Las facturas viejas no cambian
--   porque guardan su propio costo_consulta (HU-13 caso 3).
UPDATE tipo_consulta
SET nombre = ?,
    costo_base = ?
WHERE id_tipo_consulta = ?;

-- ID: SQL_TIPO_CONSULTA_CAMBIAR_ACTIVO
-- Parámetros: 1) activo 2) id_tipo_consulta
UPDATE tipo_consulta
SET activo = ?
WHERE id_tipo_consulta = ?;

-- ID: SQL_SERVICIO_LISTAR
SELECT id_servicio AS id,
       nombre,
       precio_vigente AS detalle,
       activo
FROM servicio_adicional
ORDER BY nombre;

-- ID: SQL_SERVICIO_INSERTAR
-- Parámetros: 1) nombre 2) precio_vigente (BigDecimal)
INSERT INTO servicio_adicional (nombre, precio_vigente, activo)
VALUES (?, ?, TRUE);

-- ID: SQL_SERVICIO_ACTUALIZAR
-- Parámetros: 1) nombre 2) precio_vigente (BigDecimal) 3) id_servicio
UPDATE servicio_adicional
SET nombre = ?,
    precio_vigente = ?
WHERE id_servicio = ?;

-- ID: SQL_SERVICIO_CAMBIAR_ACTIVO
-- Parámetros: 1) activo 2) id_servicio
UPDATE servicio_adicional
SET activo = ?
WHERE id_servicio = ?;

-- ID: SQL_CONVENIO_LISTAR
-- Va en: ConvenioDAO.listar
-- Devuelve: id_convenio, id_empresa, nombre, empresa, beneficios,
--   fecha_inicio, fecha_fin, activo
-- Cómo funciona: "vigente", "vencido" o "por iniciar" no salen de aquí:
--   Java los calcula comparando las fechas con hoy.
SELECT c.id_convenio,
       c.id_empresa,
       c.nombre,
       e.razon_social AS empresa,
       c.beneficios,
       c.fecha_inicio,
       c.fecha_fin,
       c.activo
FROM convenio c
JOIN empresa e ON e.id_empresa = c.id_empresa
ORDER BY c.nombre;

-- ID: SQL_CONVENIO_DESCUENTOS
-- Va en: ConvenioDAO.descuentos (HU-03, HU-14)
-- Parámetros: 1) id del convenio (int)
-- Devuelve: id_tipo_consulta, tipo_consulta, porcentaje
SELECT cd.id_tipo_consulta,
       tc.nombre AS tipo_consulta,
       cd.porcentaje
FROM convenio_descuento cd
JOIN tipo_consulta tc ON tc.id_tipo_consulta = cd.id_tipo_consulta
WHERE cd.id_convenio = ?
ORDER BY tc.nombre;

-- ID: SQL_DESCUENTO_DEL_PACIENTE
-- Va en: ConvenioDAO.descuentoDelPaciente (costo de una consulta, HU-04)
-- Parámetros: 1) id del paciente 2) id del tipo de consulta 3) fecha de hoy
-- Devuelve: porcentaje (ninguna fila = sin descuento)
-- Cómo funciona: paciente_convenio -> convenio -> convenio_descuento.
--   Las dos últimas condiciones son la definición de "vigente".
SELECT cd.porcentaje
FROM paciente_convenio pc
JOIN convenio co ON co.id_convenio = pc.id_convenio
JOIN convenio_descuento cd ON cd.id_convenio = pc.id_convenio
WHERE pc.id_persona = ?
  AND cd.id_tipo_consulta = ?
  AND co.activo
  AND CAST(? AS DATE) BETWEEN co.fecha_inicio AND co.fecha_fin;

-- ID: SQL_CONVENIO_INSERTAR
-- Va en: ConvenioDAO.insertar (paso 1 de guardar un convenio, HU-14)
-- Parámetros: 1) id de la empresa 2) nombre 3) beneficios (o null)
--   4) fecha_inicio 5) fecha_fin
INSERT INTO convenio (id_empresa, nombre, beneficios, fecha_inicio, fecha_fin, activo)
VALUES (?, ?, ?, ?, ?, TRUE);

-- ID: SQL_CONVENIO_ACTUALIZAR
-- Parámetros: 1) id de la empresa 2) nombre 3) beneficios 4) fecha_inicio
--   5) fecha_fin 6) id del convenio
UPDATE convenio
SET id_empresa = ?,
    nombre = ?,
    beneficios = ?,
    fecha_inicio = ?,
    fecha_fin = ?
WHERE id_convenio = ?;

-- ID: SQL_CONVENIO_BORRAR_DESCUENTOS
-- Va en: ConvenioDAO.reemplazarDescuentos (paso 2: borrar y volver a
--   insertar los descuentos que quedaron marcados en la pantalla)
-- Parámetros: 1) id del convenio
-- Cómo funciona: es más simple que comparar uno por uno qué cambió, y
--   como va en la misma transacción, si algo falla vuelven los de antes.
DELETE FROM convenio_descuento
WHERE id_convenio = ?;

-- ID: SQL_CONVENIO_INSERTAR_DESCUENTO
-- Parámetros: 1) id del convenio 2) id del tipo de consulta 3) porcentaje
INSERT INTO convenio_descuento (id_convenio, id_tipo_consulta, porcentaje)
VALUES (?, ?, ?);

-- ID: SQL_MEDICO_LISTAR
-- Va en: MedicoDAO.listar (HU-16)
-- Devuelve: id_persona, nombre_completo, registro_medico, especialidades, activo
-- Cómo funciona: STRING_AGG junta en un solo texto los nombres de las
--   especialidades del médico ("Medicina general, Pediatría"). Va en una
--   subconsulta para no tener que agrupar toda la consulta.
SELECT m.id_persona,
       CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS nombre_completo,
       m.registro_medico,
       COALESCE((SELECT STRING_AGG(e.nombre, ', ' ORDER BY e.nombre)
                 FROM medico_especialidad me
                 JOIN especialidad e ON e.id_especialidad = me.id_especialidad
                 WHERE me.id_medico = m.id_persona), '') AS especialidades,
       em.activo
FROM medico m
JOIN empleado em ON em.id_persona = m.id_persona
JOIN persona p ON p.id_persona = m.id_persona
ORDER BY p.primer_nombre, p.primer_apellido;

-- ID: SQL_MEDICO_DATOS
-- Va en: MedicoDAO.datos
-- Parámetros: 1) id del médico (int)
SELECT p.tipo_documento,
       p.num_documento,
       p.primer_nombre,
       p.segundo_nombre,
       p.primer_apellido,
       p.segundo_apellido,
       m.registro_medico,
       m.anios_experiencia,
       m.id_supervisor
FROM medico m
JOIN persona p ON p.id_persona = m.id_persona
WHERE m.id_persona = ?;

-- ID: SQL_MEDICO_ESPECIALIDADES
-- Parámetros: 1) id del médico
SELECT id_especialidad
FROM medico_especialidad
WHERE id_medico = ?
ORDER BY id_especialidad;

-- ID: SQL_MEDICO_HORARIOS
-- Parámetros: 1) id del médico
SELECT dia_semana,
       hora_inicio,
       hora_fin
FROM horario_medico
WHERE id_medico = ?
ORDER BY dia_semana, hora_inicio;

-- ID: SQL_EMPLEADO_INSERTAR
-- Va en: MedicoDAO.insertarEmpleado (paso 2 de crear médico: supertipo)
-- Parámetros: 1) id_persona
INSERT INTO empleado (id_persona, fecha_contratacion, salario, activo)
VALUES (?, CURRENT_DATE, NULL, TRUE);

-- ID: SQL_MEDICO_INSERTAR
-- Va en: MedicoDAO.insertar (paso 3: subtipo)
-- Parámetros: 1) id_persona 2) registro_medico 3) anios_experiencia
--   4) id del supervisor (o null)
INSERT INTO medico (id_persona, registro_medico, anios_experiencia, id_supervisor)
VALUES (?, ?, ?, ?);

-- ID: SQL_PERSONA_ACTUALIZAR_BASICOS
-- Va en: PersonaDAO.actualizarBasicos (editar médico)
-- Parámetros: 1) tipo_documento 2) num_documento 3) primer_nombre
--   4) segundo_nombre 5) primer_apellido 6) segundo_apellido 7) id_persona
UPDATE persona
SET tipo_documento = ?,
    num_documento = ?,
    primer_nombre = ?,
    segundo_nombre = ?,
    primer_apellido = ?,
    segundo_apellido = ?
WHERE id_persona = ?;

-- ID: SQL_MEDICO_ACTUALIZAR
-- Parámetros: 1) registro_medico 2) anios_experiencia 3) id del supervisor
--   (o null) 4) id_persona
UPDATE medico
SET registro_medico = ?,
    anios_experiencia = ?,
    id_supervisor = ?
WHERE id_persona = ?;

-- ID: SQL_MEDICO_BORRAR_ESPECIALIDADES
-- Parámetros: 1) id del médico
DELETE FROM medico_especialidad
WHERE id_medico = ?;

-- ID: SQL_MEDICO_INSERTAR_ESPECIALIDAD
-- Parámetros: 1) id del médico 2) id de la especialidad
INSERT INTO medico_especialidad (id_medico, id_especialidad)
VALUES (?, ?);

-- ID: SQL_MEDICO_BORRAR_HORARIOS
-- Parámetros: 1) id del médico
DELETE FROM horario_medico
WHERE id_medico = ?;

-- ID: SQL_MEDICO_INSERTAR_HORARIO
-- Parámetros: 1) id del médico 2) dia_semana (1 a 7) 3) hora_inicio
--   4) hora_fin
INSERT INTO horario_medico (id_medico, dia_semana, hora_inicio, hora_fin)
VALUES (?, ?, ?, ?);

-- ID: SQL_MEDICO_CITAS_FUTURAS
-- Va en: MedicoDAO.citasFuturas (HU-16 caso 2: avisar si el horario
--   nuevo deja citas por fuera)
-- Parámetros: 1) id del médico 2) fecha de hoy (LocalDate)
SELECT fecha,
       hora_programada
FROM cita
WHERE id_medico = ?
  AND fecha >= ?
  AND estado = 'programada'
ORDER BY fecha, hora_programada;

-- ID: SQL_EMPLEADO_CAMBIAR_ACTIVO
-- Va en: MedicoDAO.cambiarActivo (HU-16 caso 3: un médico no se borra)
-- Parámetros: 1) activo 2) id_persona
UPDATE empleado
SET activo = ?
WHERE id_persona = ?;

-- ID: SQL_MEDICO_HORARIO_DIA
-- Va en: MedicoDAO.horarioDelDia (disponibilidad, HU-02)
-- Parámetros: 1) id de la especialidad 2) dia_semana (1 a 7)
-- Devuelve: id_medico, medico, hora_inicio, hora_fin
-- Cómo funciona: las franjas de ese día de los médicos activos de esa
--   especialidad. Java las parte en bloques de 30 minutos y quita las
--   horas ocupadas (consulta siguiente).
SELECT vm.id_medico,
       vm.medico,
       h.hora_inicio,
       h.hora_fin
FROM v_medicos_especialidad vm
JOIN horario_medico h ON h.id_medico = vm.id_medico
WHERE vm.id_especialidad = ?
  AND h.dia_semana = ?
  AND vm.activo
ORDER BY vm.medico, h.hora_inicio;

-- ID: SQL_MEDICO_HORAS_OCUPADAS
-- Va en: MedicoDAO.horasOcupadas (HU-02, HU-06)
-- Parámetros: 1) fecha (LocalDate)
SELECT id_medico,
       hora_programada
FROM cita
WHERE fecha = ?
  AND estado IN ('programada', 'en curso');

-- ID: SQL_USUARIO_LISTAR
-- Va en: UsuarioDAO.listar (HU-17)
SELECT u.id_usuario,
       u.nombre_usuario,
       CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS empleado,
       u.rol,
       u.activo
FROM usuario u
JOIN persona p ON p.id_persona = u.id_persona
ORDER BY u.nombre_usuario;

-- ID: SQL_USUARIO_EMPLEADOS_SIN_USUARIO
-- Va en: UsuarioDAO.empleadosSinUsuario (HU-17 caso 1)
-- Devuelve: id_persona, nombre_completo, tipo_documento, num_documento
-- Cómo funciona: empleados activos MENOS los médicos MENOS los que ya
--   tienen usuario. En álgebra relacional es una diferencia; en SQL se
--   escribe con NOT EXISTS (o con EXCEPT).
SELECT e.id_persona,
       CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS nombre_completo,
       p.tipo_documento,
       p.num_documento
FROM empleado e
JOIN persona p ON p.id_persona = e.id_persona
WHERE e.activo
  AND NOT EXISTS (SELECT 1 FROM medico m WHERE m.id_persona = e.id_persona)
  AND NOT EXISTS (SELECT 1 FROM usuario u WHERE u.id_persona = e.id_persona)
ORDER BY p.primer_nombre, p.primer_apellido;

-- ID: SQL_USUARIO_INSERTAR
-- Va en: UsuarioDAO.insertar
-- Parámetros: 1) id_persona 2) nombre_usuario 3) contrasena_hash 4) rol
INSERT INTO usuario (id_persona, nombre_usuario, contrasena_hash, rol, activo)
VALUES (?, ?, ?, ?, TRUE);

-- ID: SQL_USUARIO_CAMBIAR_ACTIVO
-- Parámetros: 1) activo 2) id_usuario
UPDATE usuario
SET activo = ?
WHERE id_usuario = ?;


-- =====================================================================
-- 4. REPORTES DE DIRECCIÓN (HU-18 a HU-24)
-- Todos van en ReporteDAO.consultar. Los alias entre comillas dobles son
-- los títulos de las columnas en pantalla. Si el alias termina en " ($)"
-- Java muestra el valor como pesos ("$ 45.000") y si termina en " (%)"
-- como porcentaje ("7,5 %"); en el título se quita la marca.
--
-- Dos técnicas que se repiten:
-- 1. WITH filtro AS (SELECT CAST(? AS DATE) AS desde, ...): los
--    parámetros se leen UNA vez arriba, con nombre, y abajo se usan
--    f.desde, f.hasta todas las veces que haga falta. Sin esto, un filtro
--    que se usa dos veces necesitaría dos ? y Java tendría que mandar el
--    mismo valor dos veces.
--    "f.id_especialidad IS NULL OR ..." hace que el filtro sea opcional:
--    si en la pantalla eligen "Todas", Java manda NULL y la condición es
--    verdadera para todas las filas.
-- 2. Fila de total con UNION ALL: la consulta de detalle y una consulta
--    que suma el detalle, una debajo de la otra. La columna "orden" (0 =
--    detalle, 1 = total) deja el total de último y no se muestra.
--    HAVING COUNT(*) > 0 evita una fila "Total" vacía cuando no hay datos.
-- =====================================================================

-- ID: SQL_REP_SERVICIOS
-- HU-18: listado de servicios y especialidades disponibles
-- Parámetros: 1) id de la especialidad (o null = todas)
-- Cómo funciona: tres listas pegadas con UNION ALL (deben tener las mismas
--   columnas y tipos): especialidades activas con sus médicos activos,
--   tipos de consulta con su tarifa y servicios adicionales con su precio.
--   El filtro de especialidad solo recorta las especialidades: los tipos
--   de consulta y los servicios son para todas.
WITH filtro AS (
    SELECT CAST(? AS INTEGER) AS id_especialidad
)
SELECT r.tipo AS "Tipo",
       r.nombre AS "Nombre",
       r.detalle AS "Detalle",
       r.precio AS "Precio ($)"
FROM (
    SELECT 1 AS orden,
           'Especialidad' AS tipo,
           e.nombre,
           COALESCE((SELECT STRING_AGG(vm.medico, ', ' ORDER BY vm.medico)
                     FROM v_medicos_especialidad vm
                     WHERE vm.id_especialidad = e.id_especialidad
                       AND vm.activo), 'Sin médicos activos') AS detalle,
           CAST(NULL AS NUMERIC) AS precio
    FROM especialidad e
    CROSS JOIN filtro f
    WHERE e.activo
      AND (f.id_especialidad IS NULL OR e.id_especialidad = f.id_especialidad)
    UNION ALL
    SELECT 2, 'Tipo de consulta', tc.nombre, 'Tarifa de la consulta', tc.costo_base
    FROM tipo_consulta tc
    WHERE tc.activo
    UNION ALL
    SELECT 3, 'Servicio adicional', s.nombre, COALESCE(s.categoria, ''), s.precio_vigente
    FROM servicio_adicional s
    WHERE s.activo
) r
ORDER BY r.orden, r.nombre;

-- ID: SQL_REP_CITAS_PACIENTE
-- HU-19: citas agendadas por un paciente
-- Parámetros: 1) documento (String) 2) desde (LocalDate) 3) hasta (LocalDate)
-- Cómo funciona: la vista v_citas_detalle trae los nombres; se filtra por
--   el documento del paciente y el periodo (BETWEEN incluye los extremos).
--   Salen todas, en cualquier estado, de la más reciente a la más vieja.
SELECT vc.fecha AS "Fecha",
       vc.hora_programada AS "Hora",
       vc.medico AS "Médico",
       vc.tipo_consulta AS "Tipo de consulta",
       vc.estado AS "Estado"
FROM v_citas_detalle vc
WHERE vc.documento_paciente = ?
  AND vc.fecha BETWEEN ? AND ?
ORDER BY vc.fecha DESC, vc.hora_programada DESC;

-- ID: SQL_REP_INGRESOS
-- HU-20: consolidado mensual de ingresos por servicios adicionales
-- Parámetros: 1) año (int) 2) mes (int, 1 a 12)
-- Cómo funciona:
--   - periodo: MAKE_DATE(año, mes, 1) es el primer día del mes; el mes va
--     desde ese día hasta antes del primer día del mes siguiente
--     (inicio + INTERVAL '1 month'). Así sirve para meses de 28, 30 o 31.
--   - detalle: los cargos que ya están en una factura (JOIN factura), por
--     servicio. "Por cobrar" usa SUM(CASE ...): suma solo lo de facturas
--     pendientes y 0 para las demás.
--   - Al final, el detalle y su total con UNION ALL.
WITH periodo AS (
    SELECT MAKE_DATE(CAST(? AS INTEGER), CAST(? AS INTEGER), 1) AS inicio
),
detalle AS (
    SELECT s.nombre AS servicio,
           SUM(cg.cantidad) AS cantidad,
           SUM(cg.cantidad * cg.precio_aplicado) AS ingresos,
           SUM(CASE WHEN f.estado_pago = 'pendiente' THEN cg.cantidad * cg.precio_aplicado ELSE 0 END) AS por_cobrar
    FROM cargo cg
    JOIN servicio_adicional s ON s.id_servicio = cg.id_servicio
    JOIN factura f ON f.id_atencion = cg.id_atencion
    CROSS JOIN periodo p
    WHERE cg.fecha_hora >= p.inicio
      AND cg.fecha_hora < p.inicio + INTERVAL '1 month'
    GROUP BY s.nombre
)
SELECT r.servicio AS "Servicio",
       r.cantidad AS "Cantidad",
       r.ingresos AS "Ingresos ($)",
       r.por_cobrar AS "Por cobrar ($)"
FROM (
    SELECT 0 AS orden, servicio, cantidad, ingresos, por_cobrar
    FROM detalle
    UNION ALL
    SELECT 1, 'Total', SUM(cantidad), SUM(ingresos), SUM(por_cobrar)
    FROM detalle
    HAVING COUNT(*) > 0
) r
ORDER BY r.orden, r.ingresos DESC;

-- ID: SQL_REP_OCUPACION
-- HU-21: porcentaje de ocupación de los médicos
-- Parámetros: 1) desde 2) hasta 3) id de la especialidad (o null = todas)
-- Cómo funciona: ocupación = horas atendidas / horas de horario * 100.
--   - medicos: los médicos activos que cumplen el filtro (DISTINCT porque
--     Paola sale una vez por cada especialidad en la vista).
--   - horas_horario: generate_series(desde, hasta, '1 day') produce una
--     fila por cada día del periodo; cada día se cruza con las franjas
--     del horario que caen ese día de la semana (EXTRACT(ISODOW ...) da
--     1 = lunes ... 7 = domingo) y se suman sus horas. Restar dos TIME da
--     un INTERVAL; EXTRACT(EPOCH ...) lo pasa a segundos y / 3600 a horas.
--   - horas_atendidas: lo mismo con las atenciones terminadas del periodo.
--   - LEFT JOIN para que salga también el médico sin atenciones (0 %), y
--     NULLIF(x, 0) evita dividir por cero si no tenía horario.
WITH filtro AS (
    SELECT CAST(? AS DATE) AS desde,
           CAST(? AS DATE) AS hasta,
           CAST(? AS INTEGER) AS id_especialidad
),
medicos AS (
    SELECT DISTINCT vm.id_medico, vm.medico
    FROM v_medicos_especialidad vm
    CROSS JOIN filtro f
    WHERE vm.activo
      AND (f.id_especialidad IS NULL OR vm.id_especialidad = f.id_especialidad)
),
horas_horario AS (
    SELECT h.id_medico,
           SUM(EXTRACT(EPOCH FROM (h.hora_fin - h.hora_inicio)) / 3600) AS horas
    FROM filtro f
    CROSS JOIN generate_series(f.desde, f.hasta, INTERVAL '1 day') AS d(dia)
    JOIN horario_medico h ON h.dia_semana = EXTRACT(ISODOW FROM d.dia)
    GROUP BY h.id_medico
),
horas_atendidas AS (
    SELECT va.id_medico,
           SUM(EXTRACT(EPOCH FROM (va.hora_fin - va.hora_inicio)) / 3600) AS horas
    FROM v_atencion_detalle va
    CROSS JOIN filtro f
    WHERE va.hora_fin IS NOT NULL
      AND va.fecha BETWEEN f.desde AND f.hasta
    GROUP BY va.id_medico
)
SELECT m.medico AS "Médico",
       (SELECT STRING_AGG(vm.especialidad, ', ' ORDER BY vm.especialidad)
        FROM v_medicos_especialidad vm
        WHERE vm.id_medico = m.id_medico) AS "Especialidades",
       ROUND(COALESCE(hh.horas, 0), 1) AS "Horas de horario",
       ROUND(COALESCE(ha.horas, 0), 1) AS "Horas atendidas",
       ROUND(100 * COALESCE(ha.horas, 0) / NULLIF(hh.horas, 0), 1) AS "Ocupación (%)"
FROM medicos m
LEFT JOIN horas_horario hh ON hh.id_medico = m.id_medico
LEFT JOIN horas_atendidas ha ON ha.id_medico = m.id_medico
ORDER BY "Ocupación (%)" DESC NULLS LAST, m.medico;

-- ID: SQL_REP_MAS_SOLICITADOS
-- HU-22: servicios más solicitados
-- Parámetros: 1) desde 2) hasta 3) cuántos mostrar (int)
-- Cómo funciona: junta con UNION ALL las consultas atendidas por tipo
--   (cada atención cuenta 1) y los servicios adicionales cargados (suma
--   de cantidad). RANK() OVER (ORDER BY cantidad DESC) numera los
--   puestos como una tabla de posiciones: si dos empatan, comparten
--   puesto. LIMIT ? deja solo los primeros.
WITH filtro AS (
    SELECT CAST(? AS DATE) AS desde,
           CAST(? AS DATE) AS hasta
),
solicitudes AS (
    SELECT tc.nombre AS servicio,
           'Consulta' AS tipo,
           COUNT(*) AS cantidad
    FROM v_atencion_detalle va
    JOIN tipo_consulta tc ON tc.id_tipo_consulta = va.id_tipo_consulta
    CROSS JOIN filtro f
    WHERE va.fecha BETWEEN f.desde AND f.hasta
    GROUP BY tc.nombre
    UNION ALL
    SELECT s.nombre,
           'Servicio adicional',
           SUM(cg.cantidad)
    FROM cargo cg
    JOIN servicio_adicional s ON s.id_servicio = cg.id_servicio
    CROSS JOIN filtro f
    WHERE CAST(cg.fecha_hora AS DATE) BETWEEN f.desde AND f.hasta
    GROUP BY s.nombre
)
SELECT RANK() OVER (ORDER BY cantidad DESC) AS "Puesto",
       servicio AS "Servicio",
       tipo AS "Tipo",
       cantidad AS "Solicitudes"
FROM solicitudes
ORDER BY cantidad DESC, servicio
LIMIT ?;

-- ID: SQL_REP_CANCELACION
-- HU-23: tasa de cancelación (y de no asistencia) de citas
-- Parámetros: 1) desde 2) hasta 3) id de la especialidad (o null = todas)
-- Cómo funciona: las citas del periodo, agrupadas por médico. La cita no
--   guarda especialidad, así que el filtro pregunta con EXISTS si el
--   médico de la cita tiene esa especialidad. SUM(CASE WHEN ... THEN 1
--   ELSE 0 END) cuenta solo las filas que cumplen la condición.
--   100.0 (con decimal) evita la división entera (3 / 8 daría 0).
WITH filtro AS (
    SELECT CAST(? AS DATE) AS desde,
           CAST(? AS DATE) AS hasta,
           CAST(? AS INTEGER) AS id_especialidad
),
por_medico AS (
    SELECT CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS grupo,
           COUNT(*) AS citas,
           SUM(CASE WHEN c.estado = 'cancelada' THEN 1 ELSE 0 END) AS canceladas,
           SUM(CASE WHEN c.estado = 'no asistio' THEN 1 ELSE 0 END) AS no_asistio
    FROM cita c
    JOIN persona p ON p.id_persona = c.id_medico
    CROSS JOIN filtro f
    WHERE c.fecha BETWEEN f.desde AND f.hasta
      AND (f.id_especialidad IS NULL
           OR EXISTS (SELECT 1
                      FROM medico_especialidad me
                      WHERE me.id_medico = c.id_medico
                        AND me.id_especialidad = f.id_especialidad))
    GROUP BY c.id_medico, p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido
)
SELECT r.grupo AS "Médico",
       r.citas AS "Citas",
       r.canceladas AS "Canceladas",
       r.no_asistio AS "No asistió",
       ROUND(100.0 * r.canceladas / r.citas, 1) AS "Cancelación (%)",
       ROUND(100.0 * r.no_asistio / r.citas, 1) AS "No asistencia (%)"
FROM (
    SELECT 0 AS orden, grupo, citas, canceladas, no_asistio
    FROM por_medico
    UNION ALL
    SELECT 1, 'Total', SUM(citas), SUM(canceladas), SUM(no_asistio)
    FROM por_medico
    HAVING COUNT(*) > 0
) r
ORDER BY r.orden, r.grupo;

-- ID: SQL_REP_DEUDAS
-- HU-24: deudas pendientes
-- Parámetros: ninguno
-- Cómo funciona: la vista v_deudas ya trae las facturas pendientes con su
--   total, el paciente, el codeudor (relación CODEUDA) y los días de mora.
--   Se ordena de la deuda más vieja a la más nueva y se agrega el total.
SELECT r.documento AS "Documento",
       r.paciente AS "Paciente",
       r.codeudor AS "Codeudor",
       r.factura AS "Factura",
       r.fecha AS "Fecha",
       r.dias AS "Días de mora",
       r.valor AS "Valor ($)"
FROM (
    SELECT 0 AS orden, documento, paciente, codeudor, num_factura AS factura,
           fecha_emision AS fecha, dias_mora AS dias, total AS valor
    FROM v_deudas
    UNION ALL
    SELECT 1, NULL, 'Total adeudado', NULL, NULL, NULL, NULL, SUM(total)
    FROM v_deudas
    HAVING COUNT(*) > 0
) r
ORDER BY r.orden, r.dias DESC;
