-- =====================================================================
-- Salud Vital · Datos de prueba (ficticios, nunca datos reales)
-- Se corre después de 01_ddl.sql y 04_vistas.sql, en una base recién
-- creada (el 01 borra todo, así que el orden 01 -> 04 -> 02 siempre deja
-- la base igual).
--
-- LAS FECHAS SON RELATIVAS AL DÍA EN QUE SE CORRE EL SCRIPT:
--   - Lo de HOY (dias = 0) usa CURRENT_DATE.
--   - Las citas, turnos, cargos y facturas PASADOS (dias < 0) se cuentan
--     desde el jueves más reciente, no desde hoy: así cada uno cae siempre
--     en el mismo día de la semana, dentro del horario de su médico, sin
--     importar qué día se corra el script. EXTRACT(ISODOW ...) da el día
--     de la semana (1 = lunes ... 4 = jueves ... 7 = domingo) y
--     (ese número + 3) % 7 son los días que han pasado desde el jueves.
--     La fórmula es igual en los bloques 19, 20, 22 y 23 (f.fecha): si
--     se cambia en uno, se cambia en los cuatro, porque los cargos y las
--     facturas buscan su atención por esa fecha.
-- Así siempre hay citas "de hoy", atenciones abiertas y convenios
-- vigentes. Antes de grabar el video o de sustentar, correr otra vez
-- 01 -> 04 -> 02 para que "hoy" sea ese día. Conviene que sea entre
-- semana: sábado y domingo la mayoría de los médicos no atiende, así que
-- las citas de hoy sí quedarían fuera del horario.
--
-- Usuarios para entrar (la clave de los cuatro es 1234):
--   recepcion  (recepcionista)   admin  (administrador)
--   director   (director)        olenis (recepcionista DESACTIVADO, HU-01)
-- La base guarda el hash PBKDF2 de la clave, nunca la clave. Cada hash
-- se generó con:  java -cp bin seguridad.GenerarHash 1234
-- (sale distinto cada vez porque lleva una sal aleatoria, y los cuatro
-- sirven para la misma clave).
--
-- Técnica que se repite en el archivo: las tablas con llaves foráneas no
-- se llenan escribiendo los id a mano (los pone la base con IDENTITY y no
-- se conocen de antemano). Se escribe un dato que la persona sí conoce,
-- como el número de documento o el registro médico, en una lista VALUES,
-- y un JOIN busca el id:
--   INSERT INTO paciente (id_persona, ...)
--   SELECT p.id_persona, ...
--   FROM (VALUES ('1112223334', ...)) AS v(documento, ...)
--   JOIN persona p ON p.num_documento = v.documento;
-- VALUES (...) AS v(...) es una tabla escrita en la misma consulta.
--
-- Qué casos de las historias de usuario cubren estos datos: ver los
-- comentarios de cada bloque.
-- =====================================================================


-- ---------------------------------------------------------------------
-- 1. persona (18 personas)
-- Empleados con usuario (4), empleados sin usuario (2), médicos (5),
-- pacientes (7 + Felipe). Felipe Arango es empleado Y paciente: una sola fila
-- aquí, una en empleado y otra en paciente (especialización solapada).
-- Mateo es menor de edad (TI).
-- ---------------------------------------------------------------------
INSERT INTO persona (tipo_documento, num_documento, primer_nombre, segundo_nombre, primer_apellido,
                     segundo_apellido, fecha_nacimiento, sexo, email, calle, barrio, ciudad)
VALUES
    -- Empleados con usuario
    ('CC', '1116234567', 'Marta', 'Lucía', 'Gómez', 'Arango', DATE '1990-04-12', 'F',
     'marta.gomez@saludvital.test', 'Calle 26 # 30-15', 'Centro', 'Tuluá'),
    ('CC', '94321876', 'Julián', 'Andrés', 'Castaño', 'Ruiz', DATE '1985-09-03', 'M',
     'julian.castano@saludvital.test', 'Carrera 40 # 25-60', 'Alvernia', 'Tuluá'),
    ('CC', '66789123', 'Beatriz', 'Elena', 'Salazar', 'Mejía', DATE '1972-01-28', 'F',
     'beatriz.salazar@saludvital.test', 'Calle 30 # 22-10', 'Victoria', 'Tuluá'),
    ('CC', '1116987654', 'Óscar', 'David', 'Lenis', 'Torres', DATE '1995-11-19', 'M',
     NULL, 'Carrera 25 # 12-04', 'La Graciela', 'Tuluá'),
    -- Empleados sin usuario (HU-17 caso 1: salen en "empleados sin usuario")
    ('CC', '1116254789', 'Natalia', NULL, 'Ospina', 'Restrepo', DATE '1998-06-30', 'F',
     NULL, NULL, NULL, 'Tuluá'),
    ('CC', '94387112', 'Felipe', NULL, 'Arango', 'Díaz', DATE '1988-02-14', 'M',
     'felipe.arango@correo.test', 'Calle 20 # 18-33', 'Sajonia', 'Tuluá'),
    -- Médicos (el formulario de médicos no pide fecha de nacimiento ni sexo:
    -- decisión abierta 1 de ESQUEMA.md)
    ('CC', '16789012', 'Jorge', 'Iván', 'Rendón', 'Castro', NULL, NULL, NULL, NULL, NULL, NULL),
    ('CC', '38765432', 'Paola', 'Andrea', 'Vélez', 'Ríos', NULL, NULL, NULL, NULL, NULL, NULL),
    ('CC', '1116543210', 'Santiago', NULL, 'Ospina', 'Mora', NULL, NULL, NULL, NULL, NULL, NULL),
    ('CC', '31234567', 'Diana', 'Carolina', 'Ríos', 'Peña', NULL, NULL, NULL, NULL, NULL, NULL),
    ('CC', '14567890', 'Camilo', 'Andrés', 'Restrepo', 'Gil', NULL, NULL, NULL, NULL, NULL, NULL),
    -- Pacientes
    ('CC', '1112223334', 'Ana', 'María', 'Torres', 'Ruiz', DATE '1987-03-21', 'F',
     'ana.torres@correo.test', 'Calle 27 # 35-12', 'Bosques de Maracaibo', 'Tuluá'),
    ('CC', '94512870', 'Carlos', 'Andrés', 'Pérez', 'Gómez', DATE '1979-07-08', 'M',
     'carlos.perez@correo.test', 'Carrera 30 # 28-45', 'Centro', 'Tuluá'),
    ('CC', '1006543210', 'Laura', 'Sofía', 'Mejía', 'Díaz', DATE '2001-12-02', 'F',
     NULL, 'Calle 12 # 40-08', 'El Bosque', 'Tuluá'),
    ('CC', '29876123', 'María', 'Elena', 'Torres', 'Cifuentes', DATE '1960-05-17', 'F',
     NULL, 'Carrera 22 # 9-50', 'San Antonio', 'Buga'),
    ('CC', '1144098765', 'Andrés', 'Felipe', 'Torres', 'Lozano', DATE '1999-10-25', 'M',
     'andres.torres@correo.test', 'Calle 5 # 3-20', 'Fátima', 'Tuluá'),
    ('TI', '1107654321', 'Mateo', NULL, 'Pérez', 'Ortiz', DATE '2014-08-09', 'M',
     NULL, 'Carrera 30 # 28-45', 'Centro', 'Tuluá'),
    ('CC', '1116765432', 'Valentina', NULL, 'Gómez', 'Arias', DATE '1993-01-11', 'F',
     'valentina.gomez@correo.test', 'Calle 34 # 26-71', 'Tomás Uribe', 'Tuluá');


-- ---------------------------------------------------------------------
-- 2. telefono_persona (atributo multivaluado: Ana tiene dos números)
-- ---------------------------------------------------------------------
INSERT INTO telefono_persona (id_persona, telefono)
SELECT p.id_persona, v.telefono
FROM (VALUES
    ('1112223334', '3104567890'),
    ('1112223334', '6022245566'),
    ('94512870', '3157654321'),
    ('1006543210', '3001112233'),
    ('29876123', '3189998877'),
    ('1144098765', '3204445566'),
    ('1116765432', '3112223344'),
    ('94387112', '3165550101')
) AS v(documento, telefono)
JOIN persona p ON p.num_documento = v.documento;


-- ---------------------------------------------------------------------
-- 3. aseguradora y 4. telefono_aseguradora
-- "Aseguradora Antigua" está desactivada: no sale en las listas para
-- registrar pacientes, pero sí en el catálogo (HU-15 caso 2).
-- ---------------------------------------------------------------------
INSERT INTO aseguradora (nombre, nit, activo)
VALUES
    ('Aseguradora Ejemplo', '900123456', TRUE),
    ('Aseguradora del Pacífico', '900987654', TRUE),
    ('Aseguradora Antigua', '900555666', FALSE);

INSERT INTO telefono_aseguradora (id_aseguradora, telefono)
SELECT a.id_aseguradora, v.telefono
FROM (VALUES
    ('900123456', '6024860000'),
    ('900123456', '018000123456'),
    ('900987654', '6028893000')
) AS v(nit, telefono)
JOIN aseguradora a ON a.nit = v.nit;


-- ---------------------------------------------------------------------
-- 5. empresa
-- ---------------------------------------------------------------------
INSERT INTO empresa (razon_social, nit, contacto)
VALUES
    ('Empresa Ejemplo S.A.S.', '800654321', 'Recursos Humanos, 6022301010'),
    ('Transportes Ejemplo Ltda.', '800111222', 'Gerencia, 6022305050'),
    ('Colegio Ejemplo', '800333444', NULL);


-- ---------------------------------------------------------------------
-- 6. convenio: uno de cada estado (el estado se calcula, no se guarda)
--   Plan Empresarial Ejemplo: VIGENTE (empezó hace 350 días, acaba en 190)
--   Convenio Transportes:     VENCIDO (acabó hace 48 días) -> sin descuento
--   Plan Docentes 2027:       POR INICIAR (empieza en 14 días)
-- ---------------------------------------------------------------------
INSERT INTO convenio (id_empresa, nombre, beneficios, fecha_inicio, fecha_fin)
SELECT e.id_empresa, v.nombre, v.beneficios, CURRENT_DATE + v.dias_inicio, CURRENT_DATE + v.dias_fin
FROM (VALUES
    ('800654321', 'Plan Empresarial Ejemplo',
     'Descuento en consultas para empleados y sus hijos menores de 18 años.', -350, 190),
    ('800111222', 'Convenio Transportes',
     'Descuento en todas las consultas para conductores.', -685, -48),
    ('800333444', 'Plan Docentes 2027',
     'Descuento en consulta odontológica.', 14, 378)
) AS v(nit, nombre, beneficios, dias_inicio, dias_fin)
JOIN empresa e ON e.nit = v.nit;


-- ---------------------------------------------------------------------
-- 7. tipo_consulta (los cuatro tipos del enunciado)
-- ---------------------------------------------------------------------
INSERT INTO tipo_consulta (nombre, costo_base)
VALUES
    ('Consulta general', 45000),
    ('Consulta especializada', 80000),
    ('Consulta odontológica', 60000),
    ('Urgencias', 120000);


-- ---------------------------------------------------------------------
-- 8. convenio_descuento (N:M con atributo porcentaje)
-- ---------------------------------------------------------------------
INSERT INTO convenio_descuento (id_convenio, id_tipo_consulta, porcentaje)
SELECT c.id_convenio, t.id_tipo_consulta, v.porcentaje
FROM (VALUES
    ('Plan Empresarial Ejemplo', 'Consulta general', 15),
    ('Plan Empresarial Ejemplo', 'Consulta especializada', 15),
    ('Convenio Transportes', 'Consulta general', 10),
    ('Convenio Transportes', 'Consulta especializada', 10),
    ('Convenio Transportes', 'Urgencias', 10),
    ('Plan Docentes 2027', 'Consulta odontológica', 20)
) AS v(convenio, tipo, porcentaje)
JOIN convenio c ON c.nombre = v.convenio
JOIN tipo_consulta t ON t.nombre = v.tipo;


-- ---------------------------------------------------------------------
-- 9. especialidad
-- Odontología no tiene médicos: la disponibilidad dice "no hay médicos"
-- (HU-02 caso 2). Dermatología está desactivada (HU-15 caso 2).
-- ---------------------------------------------------------------------
INSERT INTO especialidad (nombre, descripcion, activo)
VALUES
    ('Medicina general', 'Consulta básica de adultos', TRUE),
    ('Pediatría', 'Niños y adolescentes', TRUE),
    ('Odontología', 'Salud oral', TRUE),
    ('Medicina de urgencias', 'Atención sin cita, todos los días de 6:00 a 22:00', TRUE),
    ('Dermatología', 'Piel, cabello y uñas', FALSE);


-- ---------------------------------------------------------------------
-- 10. servicio_adicional
-- ---------------------------------------------------------------------
INSERT INTO servicio_adicional (nombre, categoria, precio_vigente)
VALUES
    ('Laboratorio clínico', 'laboratorio', 35000),
    ('Radiografía', 'imágenes', 60000),
    ('Electrocardiograma', 'diagnóstico', 50000),
    ('Fisioterapia', 'terapia', 40000),
    ('Vacuna', 'vacunación', 10000);


-- ---------------------------------------------------------------------
-- 11. paciente (8)
-- Primero se crean todos y después (bloque 11b) se dice quién es
-- codeudor de quién: una llave foránea solo puede apuntar a un paciente
-- que ya exista.
-- ---------------------------------------------------------------------
INSERT INTO paciente (id_persona, categoria, fecha_registro)
SELECT p.id_persona, v.categoria, CURRENT_DATE + v.dias_registro
FROM (VALUES
    ('1112223334', 'afiliado', -400),
    ('94512870', 'convenio', -380),
    ('1006543210', 'particular', -300),
    ('29876123', 'afiliado', -290),
    ('1144098765', 'particular', -200),
    ('1107654321', 'convenio', -180),
    ('1116765432', 'convenio', -500),
    ('94387112', 'particular', -100)
) AS v(documento, categoria, dias_registro)
JOIN persona p ON p.num_documento = v.documento;

-- 11b. CODEUDA: María Elena responde por Andrés; Carlos por su hijo Mateo.
UPDATE paciente
SET id_codeudor = (SELECT id_persona FROM persona WHERE num_documento = '29876123')
WHERE id_persona = (SELECT id_persona FROM persona WHERE num_documento = '1144098765');

UPDATE paciente
SET id_codeudor = (SELECT id_persona FROM persona WHERE num_documento = '94512870')
WHERE id_persona = (SELECT id_persona FROM persona WHERE num_documento = '1107654321');


-- ---------------------------------------------------------------------
-- 12. paciente_afiliado (subtipo AFILIADO)
-- ---------------------------------------------------------------------
INSERT INTO paciente_afiliado (id_persona, id_aseguradora, num_afiliacion, fecha_afiliacion)
SELECT p.id_persona, a.id_aseguradora, v.num_afiliacion, CURRENT_DATE + v.dias_afiliacion
FROM (VALUES
    ('1112223334', '900123456', 'AE-2023-00451', -900),
    ('29876123', '900987654', 'AP-2019-11872', -2400)
) AS v(documento, nit, num_afiliacion, dias_afiliacion)
JOIN persona p ON p.num_documento = v.documento
JOIN aseguradora a ON a.nit = v.nit;


-- ---------------------------------------------------------------------
-- 13. paciente_convenio (subtipo CONVENIO)
-- Valentina está en el convenio VENCIDO: es paciente de convenio pero ya
-- no recibe descuento (HU-04, el descuento exige convenio vigente).
-- ---------------------------------------------------------------------
INSERT INTO paciente_convenio (id_persona, id_convenio)
SELECT p.id_persona, c.id_convenio
FROM (VALUES
    ('94512870', 'Plan Empresarial Ejemplo'),
    ('1107654321', 'Plan Empresarial Ejemplo'),
    ('1116765432', 'Convenio Transportes')
) AS v(documento, convenio)
JOIN persona p ON p.num_documento = v.documento
JOIN convenio c ON c.nombre = v.convenio;


-- ---------------------------------------------------------------------
-- 14. empleado (11: 6 administrativos y 5 médicos)
-- Diana Ríos está desactivada (HU-16 caso 3: un médico no se borra).
-- ---------------------------------------------------------------------
INSERT INTO empleado (id_persona, fecha_contratacion, salario, activo)
SELECT p.id_persona, CURRENT_DATE + v.dias_contrato, v.salario, v.activo
FROM (VALUES
    ('1116234567', -1200, 2400000, TRUE),
    ('94321876', -2000, 4200000, TRUE),
    ('66789123', -3500, 7800000, TRUE),
    ('1116987654', -700, 2400000, TRUE),
    ('1116254789', -150, 2100000, TRUE),
    ('94387112', -90, 2100000, TRUE),
    ('16789012', -3000, NULL, TRUE),
    ('38765432', -1800, NULL, TRUE),
    ('1116543210', -400, NULL, TRUE),
    ('31234567', -2500, NULL, FALSE),
    ('14567890', -2200, NULL, TRUE)
) AS v(documento, dias_contrato, salario, activo)
JOIN persona p ON p.num_documento = v.documento;


-- ---------------------------------------------------------------------
-- 15. medico (5) y 15b. SUPERVISA
-- Jorge supervisa a Paola y Paola supervisa a Santiago.
-- ---------------------------------------------------------------------
INSERT INTO medico (id_persona, registro_medico, anios_experiencia)
SELECT p.id_persona, v.registro, v.anios
FROM (VALUES
    ('16789012', 'RM-10234', 18),
    ('38765432', 'RM-20871', 9),
    ('1116543210', 'RM-31877', 3),
    ('31234567', 'RM-15520', 12),
    ('14567890', 'RM-40112', 15)
) AS v(documento, registro, anios)
JOIN persona p ON p.num_documento = v.documento;

UPDATE medico
SET id_supervisor = (SELECT id_persona FROM medico WHERE registro_medico = 'RM-10234')
WHERE registro_medico = 'RM-20871';

UPDATE medico
SET id_supervisor = (SELECT id_persona FROM medico WHERE registro_medico = 'RM-20871')
WHERE registro_medico = 'RM-31877';


-- ---------------------------------------------------------------------
-- 16. usuario (solo empleados que no son médicos)
-- ---------------------------------------------------------------------
INSERT INTO usuario (id_persona, nombre_usuario, contrasena_hash, rol, activo)
SELECT p.id_persona, v.nombre_usuario, v.hash, v.rol, v.activo
FROM (VALUES
    ('1116234567', 'recepcion',
     '210000:2Co3/hWnzZ+mcMlRku2C7Q==:sgM7Do34hksMa/7A288BhL+pCD6f7+NWO7oomuYHmy0=', 'recepcionista', TRUE),
    ('94321876', 'admin',
     '210000:6XX6FNNrTy7jTOuj6FA9UQ==:RgT52w9FqU5rcq8pJDMWy/cBXqJx0MRs4LJFZ3mSGpA=', 'administrador', TRUE),
    ('66789123', 'director',
     '210000:dxHHgFZV/KDApUVXqOQU3Q==:r7qaDydnP6MshQBfEzY6XXrev/WAPlbw41IQQ0FOVvg=', 'director', TRUE),
    ('1116987654', 'olenis',
     '210000:pc/izceG8PV2WhGiDSsNcA==:D8OZb4ayOZzVQYCqrWuAsq0Ob27fokBd9pR0uDiXN18=', 'recepcionista', FALSE)
) AS v(documento, nombre_usuario, hash, rol, activo)
JOIN persona p ON p.num_documento = v.documento;


-- ---------------------------------------------------------------------
-- 17. medico_especialidad (N:M: Paola tiene dos especialidades)
-- ---------------------------------------------------------------------
INSERT INTO medico_especialidad (id_medico, id_especialidad)
SELECT m.id_persona, e.id_especialidad
FROM (VALUES
    ('RM-10234', 'Medicina general'),
    ('RM-20871', 'Medicina general'),
    ('RM-20871', 'Pediatría'),
    ('RM-31877', 'Pediatría'),
    ('RM-15520', 'Medicina general'),
    ('RM-40112', 'Medicina de urgencias')
) AS v(registro, especialidad)
JOIN medico m ON m.registro_medico = v.registro
JOIN especialidad e ON e.nombre = v.especialidad;


-- ---------------------------------------------------------------------
-- 18. horario_medico (dia_semana: 1 = lunes ... 7 = domingo)
-- Jorge tiene dos franjas por día (mañana y tarde): la llave
-- (id_medico, dia_semana, hora_inicio) lo permite.
-- Camilo (urgencias) atiende los 7 días de 6:00 a 22:00, así siempre hay
-- un médico para probar los turnos (HU-09) a casi cualquier hora.
-- generate_series(1, 5) produce los números 1, 2, 3, 4, 5 (lunes a
-- viernes) para no escribir cinco filas iguales por franja.
-- ---------------------------------------------------------------------
INSERT INTO horario_medico (id_medico, dia_semana, hora_inicio, hora_fin)
SELECT m.id_persona, d.dia, v.hora_inicio, v.hora_fin
FROM (VALUES
    ('RM-10234', 1, 5, TIME '07:00', TIME '12:00'),
    ('RM-10234', 1, 5, TIME '14:00', TIME '18:00'),
    ('RM-20871', 1, 6, TIME '08:00', TIME '12:00'),
    ('RM-31877', 1, 5, TIME '13:00', TIME '19:00'),
    ('RM-15520', 1, 5, TIME '08:00', TIME '12:00'),
    ('RM-40112', 1, 7, TIME '06:00', TIME '22:00')
) AS v(registro, dia_desde, dia_hasta, hora_inicio, hora_fin)
JOIN medico m ON m.registro_medico = v.registro
CROSS JOIN LATERAL generate_series(v.dia_desde, v.dia_hasta) AS d(dia);


-- ---------------------------------------------------------------------
-- 19. cita
-- Historia de los últimos dos meses (finalizadas, canceladas y "no
-- asistio"), citas de HOY en varios estados y citas de la próxima semana.
-- hora_llegada se llena solo en las que el paciente sí llegó (en curso o
-- finalizada): 5 minutos antes de la hora programada.
-- fecha_creacion: 5 días antes de la cita. Fecha + hora da un TIMESTAMP.
-- f.fecha: el jueves más reciente + dias si ya pasó, o CURRENT_DATE si es
-- de hoy (explicado al comienzo del archivo). LATERAL deja que la
-- subconsulta use v.dias de cada fila.
-- ---------------------------------------------------------------------
INSERT INTO cita (id_paciente, id_medico, id_tipo_consulta, fecha, hora_programada, estado,
                  hora_llegada, fecha_creacion, fecha_cancelacion, motivo_cancelacion)
SELECT p.id_persona,
       m.id_persona,
       t.id_tipo_consulta,
       f.fecha,
       v.hora,
       v.estado,
       CASE WHEN v.estado IN ('en curso', 'finalizada') THEN v.hora - INTERVAL '5 minutes' END,
       f.fecha - 5 + TIME '10:00',
       CASE WHEN v.estado = 'cancelada' THEN f.fecha - 1 + TIME '17:00' END,
       v.motivo
FROM (VALUES
    -- Historia
    ('1112223334', 'RM-10234', 'Consulta general',       -62, TIME '08:00', 'finalizada', NULL),
    ('94512870',   'RM-10234', 'Consulta general',       -55, TIME '09:00', 'finalizada', NULL),
    ('1006543210', 'RM-20871', 'Consulta especializada', -48, TIME '10:00', 'finalizada', NULL),
    ('1144098765', 'RM-10234', 'Consulta general',       -45, TIME '11:00', 'cancelada', 'El paciente está de viaje'),
    ('29876123',   'RM-10234', 'Consulta general',       -41, TIME '07:30', 'finalizada', NULL),
    ('1107654321', 'RM-31877', 'Consulta especializada', -34, TIME '14:00', 'finalizada', NULL),
    ('1006543210', 'RM-20871', 'Consulta especializada', -30, TIME '08:00', 'cancelada', 'La paciente pidió otra fecha'),
    ('1112223334', 'RM-20871', 'Consulta general',       -27, TIME '08:30', 'finalizada', NULL),
    ('1144098765', 'RM-10234', 'Consulta general',       -24, TIME '10:00', 'no asistio', NULL),
    ('1116765432', 'RM-10234', 'Consulta general',       -20, TIME '09:30', 'finalizada', NULL),
    ('94512870',   'RM-20871', 'Consulta especializada', -13, TIME '10:30', 'finalizada', NULL),
    ('94512870',   'RM-10234', 'Consulta general',        -9, TIME '16:00', 'cancelada', 'Calamidad doméstica'),
    ('94387112',   'RM-10234', 'Consulta general',        -6, TIME '15:00', 'finalizada', NULL),
    ('1116765432', 'RM-20871', 'Consulta general',        -5, TIME '11:00', 'no asistio', NULL),
    ('1006543210', 'RM-10234', 'Consulta general',        -2, TIME '08:00', 'finalizada', NULL),
    ('29876123',   'RM-20871', 'Consulta general',        -1, TIME '09:00', 'finalizada', NULL),
    -- Hoy: Ana ya está en consulta; las demás esperan llegada (HU-08)
    ('1112223334', 'RM-10234', 'Consulta general',         0, TIME '08:00', 'en curso', NULL),
    ('1006543210', 'RM-20871', 'Consulta general',         0, TIME '09:00', 'programada', NULL),
    ('29876123',   'RM-10234', 'Consulta general',         0, TIME '10:00', 'programada', NULL),
    ('94512870',   'RM-20871', 'Consulta especializada',   0, TIME '10:30', 'programada', NULL),
    ('1116765432', 'RM-10234', 'Consulta general',         0, TIME '11:00', 'cancelada', 'Avisó que no puede venir'),
    ('1107654321', 'RM-31877', 'Consulta especializada',   0, TIME '14:00', 'programada', NULL)
) AS v(documento, registro, tipo, dias, hora, estado, motivo)
CROSS JOIN LATERAL (
    SELECT CASE WHEN v.dias < 0
                THEN CURRENT_DATE - (CAST(EXTRACT(ISODOW FROM CURRENT_DATE) AS INTEGER) + 3) % 7
                ELSE CURRENT_DATE
           END + v.dias AS fecha
) AS f
JOIN persona p ON p.num_documento = v.documento
JOIN medico m ON m.registro_medico = v.registro
JOIN tipo_consulta t ON t.nombre = v.tipo;

-- Citas de la próxima semana (programadas). Se cuentan desde el próximo
-- lunes para que caigan en días con horario: EXTRACT(ISODOW ...) da el
-- día de la semana de hoy (1 = lunes ... 7 = domingo), así que
-- hoy + (8 - ese número) es el lunes que viene.
INSERT INTO cita (id_paciente, id_medico, id_tipo_consulta, fecha, hora_programada, estado, fecha_creacion)
SELECT p.id_persona, m.id_persona, t.id_tipo_consulta, l.lunes + v.dias_desde_lunes, v.hora, 'programada',
       CURRENT_DATE - 1 + TIME '11:00'
FROM (VALUES
    ('1144098765', 'RM-10234', 'Consulta general',       0, TIME '08:00'),
    ('94512870',   'RM-10234', 'Consulta general',       0, TIME '08:30'),
    ('1107654321', 'RM-31877', 'Consulta especializada', 1, TIME '15:00'),
    ('1112223334', 'RM-20871', 'Consulta general',       2, TIME '09:00')
) AS v(documento, registro, tipo, dias_desde_lunes, hora)
CROSS JOIN (SELECT CURRENT_DATE + (8 - CAST(EXTRACT(ISODOW FROM CURRENT_DATE) AS INTEGER)) AS lunes) AS l
JOIN persona p ON p.num_documento = v.documento
JOIN medico m ON m.registro_medico = v.registro
JOIN tipo_consulta t ON t.nombre = v.tipo;


-- ---------------------------------------------------------------------
-- 20. turno (pacientes sin cita, HU-09). El número vuelve a 1 cada día.
-- Hoy: Andrés ya fue atendido (falta cobrarle), Felipe espera y
-- Valentina canceló.
-- ---------------------------------------------------------------------
INSERT INTO turno (id_paciente, id_medico, id_tipo_consulta, fecha, num_turno, hora_asignacion, estado)
SELECT p.id_persona, m.id_persona, t.id_tipo_consulta, f.fecha, v.numero, v.hora, v.estado
FROM (VALUES
    ('1112223334', 'RM-40112', 'Urgencias', -15, 1, TIME '07:10', 'atendido'),
    ('1006543210', 'RM-40112', 'Urgencias', -15, 2, TIME '07:40', 'cancelado'),
    ('1144098765', 'RM-40112', 'Urgencias',  -3, 1, TIME '20:05', 'atendido'),
    ('1144098765', 'RM-40112', 'Urgencias',   0, 1, TIME '07:40', 'atendido'),
    ('94387112',   'RM-40112', 'Urgencias',   0, 2, TIME '08:30', 'en espera'),
    ('1116765432', 'RM-40112', 'Urgencias',   0, 3, TIME '08:50', 'cancelado')
) AS v(documento, registro, tipo, dias, numero, hora, estado)
CROSS JOIN LATERAL (
    SELECT CASE WHEN v.dias < 0
                THEN CURRENT_DATE - (CAST(EXTRACT(ISODOW FROM CURRENT_DATE) AS INTEGER) + 3) % 7
                ELSE CURRENT_DATE
           END + v.dias AS fecha
) AS f
JOIN persona p ON p.num_documento = v.documento
JOIN medico m ON m.registro_medico = v.registro
JOIN tipo_consulta t ON t.nombre = v.tipo;


-- ---------------------------------------------------------------------
-- 21. atencion
-- Toda cita finalizada o en curso tuvo una atención; todo turno atendido
-- también. Aquí no hace falta VALUES: se sacan de la tabla cita y de la
-- tabla turno con INSERT ... SELECT.
-- Las finalizadas empiezan 5 minutos después de la hora y duran 25; la
-- de hoy en curso no tiene hora_fin (sigue abierta: HU-10).
-- ---------------------------------------------------------------------
INSERT INTO atencion (id_cita, hora_inicio, hora_fin)
SELECT id_cita,
       hora_programada + INTERVAL '5 minutes',
       CASE WHEN estado = 'finalizada' THEN hora_programada + INTERVAL '30 minutes' END
FROM cita
WHERE estado IN ('finalizada', 'en curso')
ORDER BY fecha, hora_programada;

INSERT INTO atencion (id_turno, hora_inicio, hora_fin, observaciones)
SELECT id_turno,
       hora_asignacion + INTERVAL '10 minutes',
       hora_asignacion + INTERVAL '40 minutes',
       'Atención de urgencias sin cita'
FROM turno
WHERE estado = 'atendido'
ORDER BY fecha, num_turno;


-- ---------------------------------------------------------------------
-- 22. cargo (servicios adicionales cargados a una atención, HU-10)
-- La atención se reconoce por el paciente y el día (cada paciente tiene
-- a lo sumo una atención por día en estos datos). Como el paciente y la
-- fecha están en la cita o en el turno, se buscan con la vista
-- v_atencion_detalle (por eso 04_vistas.sql se corre antes que este).
-- El laboratorio de hace 62 días se cobró a 32.000: era el precio de ese
-- momento. precio_aplicado lo congela aunque hoy valga 35.000.
-- ---------------------------------------------------------------------
INSERT INTO cargo (id_atencion, id_servicio, fecha_hora, cantidad, precio_aplicado)
SELECT a.id_atencion, s.id_servicio, f.fecha + v.hora, v.cantidad, v.precio
FROM (VALUES
    ('1112223334', -62, 'Laboratorio clínico', 1, 32000, TIME '08:20'),
    ('94512870',   -55, 'Electrocardiograma',  1, 50000, TIME '09:20'),
    ('1006543210', -48, 'Radiografía',         1, 60000, TIME '10:25'),
    ('29876123',   -41, 'Laboratorio clínico', 2, 35000, TIME '07:50'),
    ('1107654321', -34, 'Vacuna',              2, 10000, TIME '14:20'),
    ('1112223334', -27, 'Laboratorio clínico', 1, 35000, TIME '08:50'),
    ('1116765432', -20, 'Fisioterapia',        1, 40000, TIME '09:50'),
    ('1112223334', -15, 'Radiografía',         1, 60000, TIME '07:30'),
    ('1112223334', -15, 'Laboratorio clínico', 1, 35000, TIME '07:35'),
    ('94512870',   -13, 'Radiografía',         1, 60000, TIME '10:50'),
    ('1144098765',  -3, 'Laboratorio clínico', 1, 35000, TIME '20:30'),
    ('1006543210',  -2, 'Laboratorio clínico', 1, 35000, TIME '08:15'),
    ('1006543210',  -2, 'Electrocardiograma',  1, 50000, TIME '08:20'),
    ('1112223334',   0, 'Laboratorio clínico', 1, 35000, TIME '08:20'),
    ('1144098765',   0, 'Radiografía',         1, 60000, TIME '08:00')
) AS v(documento, dias, servicio, cantidad, precio, hora)
CROSS JOIN LATERAL (
    SELECT CASE WHEN v.dias < 0
                THEN CURRENT_DATE - (CAST(EXTRACT(ISODOW FROM CURRENT_DATE) AS INTEGER) + 3) % 7
                ELSE CURRENT_DATE
           END + v.dias AS fecha
) AS f
JOIN persona p ON p.num_documento = v.documento
JOIN servicio_adicional s ON s.nombre = v.servicio
JOIN v_atencion_detalle a ON a.id_paciente = p.id_persona AND a.fecha = f.fecha;


-- ---------------------------------------------------------------------
-- 23. factura (una por atención terminada, en orden de fecha)
-- costo_consulta = la tarifa del tipo de consulta; porcentaje_descuento
-- = el del convenio vigente ese día (Carlos y Mateo tienen 15 %; el
-- convenio de Valentina ya estaba vencido, por eso 0).
-- Pendientes (deudas, HU-12): F-0006 y F-0013 (María Elena tiene la
-- última, y es codeudora de Andrés, que debe la F-0011), F-0009 de Carlos.
-- F-0004 se emitió pendiente y se pagó 11 días después: la fecha de pago
-- es la de emisión + (dias_pago - dias).
-- Las dos atenciones de HOY quedan sin factura para probar la caja.
-- ---------------------------------------------------------------------
INSERT INTO factura (num_factura, id_atencion, fecha_emision, costo_consulta, porcentaje_descuento,
                     estado_pago, metodo_pago, fecha_pago)
SELECT v.numero, a.id_atencion, f.fecha, tc.costo_base, v.porcentaje,
       v.estado, v.metodo, f.fecha + (v.dias_pago - v.dias)
FROM (VALUES
    ('F-0001', '1112223334', -62,  0, 'pagada', 'efectivo', -62),
    ('F-0002', '94512870',   -55, 15, 'pagada', 'tarjeta', -55),
    ('F-0003', '1006543210', -48,  0, 'pagada', 'transferencia', -48),
    ('F-0004', '29876123',   -41,  0, 'pagada', 'transferencia', -30),
    ('F-0005', '1107654321', -34, 15, 'pagada', 'efectivo', -34),
    ('F-0006', '1112223334', -27,  0, 'pendiente', NULL, NULL),
    ('F-0007', '1116765432', -20,  0, 'pagada', 'efectivo', -20),
    ('F-0008', '1112223334', -15,  0, 'pagada', 'tarjeta', -15),
    ('F-0009', '94512870',   -13, 15, 'pendiente', NULL, NULL),
    ('F-0010', '94387112',    -6,  0, 'pagada', 'tarjeta', -6),
    ('F-0011', '1144098765',  -3,  0, 'pendiente', NULL, NULL),
    ('F-0012', '1006543210',  -2,  0, 'pagada', 'efectivo', -2),
    ('F-0013', '29876123',    -1,  0, 'pendiente', NULL, NULL)
) AS v(numero, documento, dias, porcentaje, estado, metodo, dias_pago)
CROSS JOIN LATERAL (
    SELECT CASE WHEN v.dias < 0
                THEN CURRENT_DATE - (CAST(EXTRACT(ISODOW FROM CURRENT_DATE) AS INTEGER) + 3) % 7
                ELSE CURRENT_DATE
           END + v.dias AS fecha
) AS f
JOIN persona p ON p.num_documento = v.documento
JOIN v_atencion_detalle a ON a.id_paciente = p.id_persona AND a.fecha = f.fecha
JOIN tipo_consulta tc ON tc.id_tipo_consulta = a.id_tipo_consulta
ORDER BY v.numero;
