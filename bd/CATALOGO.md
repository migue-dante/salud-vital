# Catálogo de consultas (contrato 2)

Responsable: Kevin López. Cada fila es una consulta que la aplicación necesita. Miguel la pega en el DAO indicado sin cambiarla; si algo no cuadra, se corrige aquí y en `03_consultas.sql`.

Estado: `pendiente` · `probada` (en pgAdmin) · `entregada` (ya está en el DAO).

| ID | Va en | Qué hace | Parámetros, en orden | Devuelve (columnas exactas) | HU | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| SQL_USUARIO_LOGIN | UsuarioDAO.buscarParaLogin | Trae el usuario con su hash, si está activo y su rol ('recepcionista', 'administrador' o 'director'). **Corrección Entrega 1 (obs. 4):** el rol es la columna `usuario.rol`, ya no sale de las tablas recepcionista y administrador | 1) nombre de usuario (String) | id_usuario, id_persona, contrasena_hash, activo, rol | HU-01 | pendiente |
| SQL_PACIENTE_BUSCAR | PacienteDAO.buscar | Busca pacientes por documento o por nombre. **Corrección Entrega 1 (obs. 3):** `categoria` es la columna discriminadora de paciente, no una tabla tipo_paciente | 1) texto (String, Java le agrega %) | id_persona, num_documento, nombre_completo, categoria | HU-05 | pendiente |
| SQL_CITA_CHOQUE | CitaDAO.existeChoque | Cuenta las citas activas del médico en esa fecha y hora | 1) id del médico (int) 2) fecha (LocalDate) 3) hora (LocalTime) | cantidad | HU-06 | pendiente |
| SQL_CITA_CANCELAR | CitaDAO.cancelar | Pasa a cancelada una cita, solo si está programada, con fecha y motivo | 1) motivo (String) 2) id de la cita (int) | Filas afectadas: 1 o 0 | HU-07 | pendiente |
| SQL_REP_CANCELACION | ReporteDAO.consultar | Porcentaje de citas canceladas y de no asistencia en un periodo | 1) desde (LocalDate) 2) hasta (LocalDate) 3) id de la especialidad (int, o null = todas) | Columnas con alias legibles: la pantalla las muestra tal cual | HU-23 | pendiente |
| SQL_CITA_INSERTAR | CitaDAO.insertar | Crea la cita en estado programada (Java pide el id_cita generado) | 1) id paciente 2) id médico 3) id tipo de consulta 4) fecha (LocalDate) 5) hora (LocalTime). **Corrección Entrega 1 (obs. 4 y 5):** se quitó el id de la recepcionista | Filas afectadas: 1 | HU-06 | pendiente |
| SQL_CITA_LISTAR_DIA | CitaDAO.delDia | Citas de un día, ordenadas por hora | 1) fecha (LocalDate) | id_cita, hora_programada, paciente, medico, tipo_consulta, estado | HU-07, HU-08 | pendiente |
| SQL_FACTURA_DATOS_COBRO | FacturaDAO.datosCobro | Lo necesario para facturar una atención | 1) id de la atención (int) | hora_fin, facturas, costo_base, porcentaje_descuento, total_cargos, id_cita | HU-11 | pendiente |
| SQL_FACTURA_INSERTAR | FacturaDAO.insertar | Crea la factura con la fecha de hoy (Java pide el id_factura generado) | 1) id atención 2) total (BigDecimal) 3) estado_pago 4) método de pago (o null) 5) fecha de pago (LocalDate o null) | Filas afectadas: 1 | HU-11, HU-12 | pendiente |
| SQL_CITA_FINALIZAR | FacturaDAO.finalizarCita | Pasa la cita de en curso a finalizada | 1) id de la cita (int) | Filas afectadas: 1 | HU-11 | pendiente |
| SQL_FACTURA_PENDIENTES | FacturaDAO.pendientes | Facturas pendientes (deudas) de un paciente | 1) id del paciente (int) | id_factura, num_factura, fecha, total | HU-12 | pendiente |
| SQL_FACTURA_PAGAR | FacturaDAO.pagar | Pasa a pagada con la fecha de hoy, solo si está pendiente | 1) método de pago (String) 2) id de la factura (int) | Filas afectadas: 1 o 0 | HU-12 | pendiente |
| SQL_REP_SERVICIOS, SQL_REP_CITAS_PACIENTE, SQL_REP_INGRESOS, SQL_REP_OCUPACION, SQL_REP_MAS_SOLICITADOS, SQL_REP_DEUDAS | ReporteDAO.consultar | Los demás reportes de dirección | Ver la ficha de cada uno en ReporteDAO | Columnas con alias legibles: la pantalla las muestra tal cual | HU-18 a HU-22, HU-24 | pendiente |
