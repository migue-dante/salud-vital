-- =====================================================================
-- Salud Vital · Vistas
-- Orden: 01_ddl.sql -> 04_vistas.sql -> 02_datos_prueba.sql. Una vista no
-- guarda datos, solo la consulta, así que puede crearse con las tablas
-- vacías; y el 02 usa v_atencion_detalle para ubicar las atenciones.
--
-- Qué es una vista: una consulta guardada con nombre. Se usa como si
-- fuera una tabla (SELECT ... FROM v_factura_total), pero cada vez que se
-- consulta, PostgreSQL corre la consulta de adentro con los datos de ese
-- momento. Sirven para:
--   1. Escribir una sola vez un cálculo que se repite (el total de la
--      factura lo usan la caja, la alerta de deuda y dos reportes).
--   2. Esconder los JOIN largos: el DAO lee "paciente" y "medico" ya armados.
--   3. Calcular atributos derivados sin guardarlos (el total, los días de
--      mora), así nunca quedan desactualizados.
--
-- Orden: una vista que usa otra va después (v_factura_total usa
-- v_atencion_detalle y v_deudas usa v_factura_total). Cada una empieza con
-- DROP VIEW IF EXISTS para poder correr el archivo muchas veces.
-- =====================================================================

DROP VIEW IF EXISTS v_deudas;
DROP VIEW IF EXISTS v_factura_total;
DROP VIEW IF EXISTS v_atencion_detalle;
DROP VIEW IF EXISTS v_citas_detalle;
DROP VIEW IF EXISTS v_medicos_especialidad;


-- ---------------------------------------------------------------------
-- v_medicos_especialidad
-- Una fila por cada pareja (médico, especialidad), con el nombre completo
-- del médico y si está activo. Junta las tablas de la especialización
-- PERSONA -> EMPLEADO -> MEDICO con la N:M TIENE_ESPECIALIDAD.
-- La usan: disponibilidad (HU-02), turnos (HU-09) y los reportes.
--
-- CONCAT_WS(' ', a, b, c, d) une los textos con un espacio y SALTA los
-- NULL: si no hay segundo nombre no queda un doble espacio. Con el
-- operador || un solo NULL volvería NULL todo el nombre.
-- ---------------------------------------------------------------------
CREATE VIEW v_medicos_especialidad AS
SELECT m.id_persona AS id_medico,
       CONCAT_WS(' ', p.primer_nombre, p.segundo_nombre, p.primer_apellido, p.segundo_apellido) AS medico,
       m.registro_medico,
       e.id_especialidad,
       e.nombre AS especialidad,
       em.activo
FROM medico m
JOIN empleado em ON em.id_persona = m.id_persona
JOIN persona p ON p.id_persona = m.id_persona
JOIN medico_especialidad me ON me.id_medico = m.id_persona
JOIN especialidad e ON e.id_especialidad = me.id_especialidad;


-- ---------------------------------------------------------------------
-- v_citas_detalle
-- Cada cita con los nombres que la pantalla y los reportes muestran en
-- vez de los id: documento y nombre del paciente, nombre del médico y
-- nombre del tipo de consulta. persona aparece dos veces (una para el
-- paciente y otra para el médico), por eso lleva dos alias: pp y pm.
-- La usan: lista de citas del día (HU-07) y el reporte HU-19.
-- ---------------------------------------------------------------------
CREATE VIEW v_citas_detalle AS
SELECT c.id_cita,
       c.fecha,
       c.hora_programada,
       c.estado,
       c.hora_llegada,
       c.id_paciente,
       pp.num_documento AS documento_paciente,
       CONCAT_WS(' ', pp.primer_nombre, pp.segundo_nombre, pp.primer_apellido, pp.segundo_apellido) AS paciente,
       c.id_medico,
       CONCAT_WS(' ', pm.primer_nombre, pm.segundo_nombre, pm.primer_apellido, pm.segundo_apellido) AS medico,
       c.id_tipo_consulta,
       tc.nombre AS tipo_consulta
FROM cita c
JOIN persona pp ON pp.id_persona = c.id_paciente
JOIN persona pm ON pm.id_persona = c.id_medico
JOIN tipo_consulta tc ON tc.id_tipo_consulta = c.id_tipo_consulta;


-- ---------------------------------------------------------------------
-- v_atencion_detalle
-- Una atención viene de una cita O de un turno (ck_atencion_origen). El
-- paciente, el médico, el tipo de consulta y la fecha están en la cita o
-- en el turno, no en la atención (para no guardar dos veces el mismo dato).
-- Esta vista los trae de donde estén:
--   - LEFT JOIN con cita y LEFT JOIN con turno: uno de los dos queda en
--     NULL (LEFT JOIN conserva la atención aunque no tenga pareja).
--   - COALESCE(c.x, t.x) devuelve el primer valor que no sea NULL: el de
--     la cita si vino de cita, el del turno si vino de turno.
-- La usan: caja (HU-10, HU-11), turnos (médico libre) y los reportes.
-- ---------------------------------------------------------------------
CREATE VIEW v_atencion_detalle AS
SELECT a.id_atencion,
       a.id_cita,
       a.id_turno,
       CASE WHEN a.id_cita IS NOT NULL THEN 'cita' ELSE 'turno' END AS origen,
       COALESCE(c.fecha, t.fecha) AS fecha,
       COALESCE(c.id_paciente, t.id_paciente) AS id_paciente,
       COALESCE(c.id_medico, t.id_medico) AS id_medico,
       COALESCE(c.id_tipo_consulta, t.id_tipo_consulta) AS id_tipo_consulta,
       a.hora_inicio,
       a.hora_fin,
       a.observaciones
FROM atencion a
LEFT JOIN cita c ON c.id_cita = a.id_cita
LEFT JOIN turno t ON t.id_turno = a.id_turno;


-- ---------------------------------------------------------------------
-- v_factura_total
-- Calcula el atributo derivado [total] de FACTURA (no se guarda):
--   valor_descuento = costo_consulta * porcentaje_descuento / 100
--   total           = costo_consulta - valor_descuento + total_cargos
-- total_cargos sale de una subconsulta agrupada: la suma de
-- cantidad * precio_aplicado de los cargos de cada atención. Va con LEFT
-- JOIN y COALESCE(..., 0) porque una atención puede no tener cargos.
-- ROUND(..., 2) redondea el descuento a centavos igual que Java
-- (CostoService, RoundingMode.HALF_UP).
-- La usan: deuda del paciente (HU-06 caso 3), facturas pendientes
-- (HU-12) y v_deudas.
-- ---------------------------------------------------------------------
CREATE VIEW v_factura_total AS
SELECT f.id_factura,
       f.num_factura,
       f.id_atencion,
       va.id_paciente,
       f.fecha_emision,
       f.costo_consulta,
       f.porcentaje_descuento,
       ROUND(f.costo_consulta * f.porcentaje_descuento / 100, 2) AS valor_descuento,
       COALESCE(cg.total_cargos, 0) AS total_cargos,
       f.costo_consulta
           - ROUND(f.costo_consulta * f.porcentaje_descuento / 100, 2)
           + COALESCE(cg.total_cargos, 0) AS total,
       f.estado_pago,
       f.metodo_pago,
       f.fecha_pago
FROM factura f
JOIN v_atencion_detalle va ON va.id_atencion = f.id_atencion
LEFT JOIN (
    SELECT id_atencion, SUM(cantidad * precio_aplicado) AS total_cargos
    FROM cargo
    GROUP BY id_atencion
) cg ON cg.id_atencion = f.id_atencion;


-- ---------------------------------------------------------------------
-- v_deudas
-- Las facturas pendientes (una deuda es una factura sin pagar, HU-12),
-- con el paciente, su codeudor (relación CODEUDA) y los días que lleva
-- sin pagar. Restar dos DATE en PostgreSQL da el número de días.
-- La usa: el reporte de deudas pendientes (HU-24).
-- ---------------------------------------------------------------------
CREATE VIEW v_deudas AS
SELECT ft.id_factura,
       ft.num_factura,
       ft.fecha_emision,
       CURRENT_DATE - ft.fecha_emision AS dias_mora,
       ft.id_paciente,
       pp.num_documento AS documento,
       CONCAT_WS(' ', pp.primer_nombre, pp.segundo_nombre, pp.primer_apellido, pp.segundo_apellido) AS paciente,
       CONCAT_WS(' ', pc.primer_nombre, pc.segundo_nombre, pc.primer_apellido, pc.segundo_apellido) AS codeudor,
       ft.total
FROM v_factura_total ft
JOIN paciente pa ON pa.id_persona = ft.id_paciente
JOIN persona pp ON pp.id_persona = pa.id_persona
LEFT JOIN persona pc ON pc.id_persona = pa.id_codeudor
WHERE ft.estado_pago = 'pendiente';
