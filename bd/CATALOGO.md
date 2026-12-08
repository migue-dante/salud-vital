# Catálogo de consultas (contrato 2)

Responsable: Kevin López. Cada fila es una consulta que la aplicación necesita. Miguel la pega en el DAO indicado sin cambiarla; si algo no cuadra, se corrige aquí y en `03_consultas.sql`.

Estado: `pendiente` · `probada` (en pgAdmin) · `entregada` (ya está en el DAO).

| ID | Va en | Qué hace | Parámetros, en orden | Devuelve (columnas exactas) | HU | Estado |
| --- | --- | --- | --- | --- | --- | --- |
| SQL_USUARIO_LOGIN | UsuarioDAO.buscarParaLogin | Trae el usuario con su hash, si está activo y su rol ('recepcionista', 'administrador' o 'director') | 1) nombre de usuario (String) | id_usuario, id_persona, contrasena_hash, activo, rol | HU-01 | pendiente |
| SQL_PACIENTE_BUSCAR | PacienteDAO.buscar | Busca pacientes por documento o por nombre | 1) texto (String, Java le agrega %) | id_persona, num_documento, nombre_completo, categoria | HU-05 | pendiente |
| SQL_CITA_CHOQUE | CitaDAO.existeChoque | Cuenta las citas activas del médico en esa fecha y hora | 1) id del médico (int) 2) fecha (LocalDate) 3) hora (LocalTime) | cantidad | HU-06 | pendiente |
| SQL_CITA_CANCELAR | CitaDAO.cancelar | Pasa a cancelada una cita, solo si está programada, con fecha y motivo | 1) motivo (String) 2) id de la cita (int) | Filas afectadas: 1 o 0 | HU-07 | pendiente |
| SQL_REP_CANCELACION | ReporteDAO.tasaCancelacion | Porcentaje de citas canceladas por médico en un periodo | 1) desde (LocalDate) 2) hasta (LocalDate) | medico, total_citas, canceladas, tasa | HU-23 | pendiente |
