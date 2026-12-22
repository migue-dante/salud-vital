# Correcciones de la Entrega 1 · nota de cambios

La entrega final exige una "tabla que indica qué se corrigió, por qué y en qué página aparece la versión corregida". Esta es la base para esa tabla. La columna **Página** se llena cuando el PDF final esté armado.

En el código, cada cambio lleva un comentario que empieza por `CORRECCIÓN ENTREGA 1 (observación N)`. Para encontrarlos todos:

```bash
grep -rn "CORRECCIÓN ENTREGA 1" src bd
```

## 1. Observaciones del docente

| # | Observación del docente | Qué se corrigió | Por qué | Dónde (código y documentación) | Página |
| --- | --- | --- | --- | --- | --- |
| 1 | La calidad del diagrama es deficiente, incluso en la imagen del Drive. | Se rehízo el MER completo como dibujo vectorial (PDF), con una imagen PNG de 6810 × 3353 px y el archivo editable de draw.io (`MER_SaludVital.*`, carpeta del proyecto `salud-vital/entrega1-corregida/`). | Una imagen pegada y reducida pierde resolución y no se puede leer. | Documento PDF, sección 3.1 / 3.2 | |
| 2 | Hay palabras o frases encimadas sobre otros elementos del diagrama. | Cada atributo tiene su propio óvalo con espacio libre y ninguna línea pasa por encima de un texto (revisado con un chequeo automático: 0 textos encimados). Se agregó una leyenda de la notación. | Un texto encimado no se puede leer. | Documento PDF, sección 3.1 / 3.2 | |
| 3 | Los tipos de paciente son una especialización de paciente, no una entidad aparte. | Se eliminó la entidad TIPO_PACIENTE y la relación "pertenece". PACIENTE es ahora un supertipo con especialización **disjunta y total** en AFILIADO (aseguradora, número y fecha de afiliación), PARTICULAR y CONVENIO (convenio empresarial). | Cada tipo de paciente tiene datos propios, así que son subtipos y no valores de un catálogo. | `src/modelo/SubtipoPaciente.java` (nuevo), `PacienteNuevo`, `PacienteResumen`, `AtencionActiva`, `PacienteService.validarSubtipo`, `PacienteDAO`, `PacientesPanel`, `CostosPanel`, `AtencionPanel`, `bd/ESQUEMA.md`, `bd/CATALOGO.md` | |
| 4 | Recepcionista y administrador son roles: no son entidades porque no hacen parte de la lógica del negocio. | Se eliminaron los subtipos RECEPCIONISTA y ADMINISTRADOR de EMPLEADO (y sus tablas). El rol es ahora un atributo de USUARIO (`usuario.rol`: recepcionista, administrador o director) y lo elige el administrador al crear el usuario. EMPLEADO solo se especializa en MEDICO. | El rol solo controla permisos en la aplicación; no guarda datos del negocio. | `src/seguridad/Rol.java`, `Sesion.java`, `EmpleadoSinUsuario`, `UsuarioNuevo`, `UsuarioService`, `UsuarioDAO`, `UsuariosPanel` (selector de rol), `bd/ESQUEMA.md`, `bd/CATALOGO.md` | |
| 5 | Se representan como relaciones actividades operativas que no son funciones del sistema, como "asigna turno". | Se eliminó REGISTRA (recepcionista–cita): la cita ya no guarda qué recepcionista la agendó. SOLICITA_TURNO y ASIGNA_TURNO sí unen datos, pero tenían nombre de actividad: se renombraron a TIENE_TURNO (PACIENTE–TURNO) y TURNO_CON (TURNO–MEDICO). Las de la cita quedan TIENE_CITA (PACIENTE–CITA) y CITA_CON (CITA–MEDICO). | Las relaciones del MER deben representar asociaciones entre datos, no acciones que hace una persona. | `CitaDAO.insertar` (pasó de 6 a 5 parámetros), `CitaService.agendar`, `TurnoNuevo`, `Sesion`, `bd/ESQUEMA.md` (sin `cita.id_recepcionista`), `bd/CATALOGO.md` | |

## 2. Otras inconsistencias encontradas en la Entrega 1

No las señaló el docente. Ya están corregidas en el documento "Entrega 1 corregida" (tablas de correcciones del anexo).

| Qué | Dónde | Corrección |
| --- | --- | --- |
| Dice "Se reúnen 25 historias", pero hay 24 (de HU-01 a HU-24). | Sección 2 | Se agregó la HU-25, "Registrar el fin de la atención": ninguna historia decía quién registra la hora de fin. |
| Las citas usan el estado "agendada", pero ESTADO_CITA y el código usan "programada". | HU-06 caso 1, HU-07 caso 1, HU-08 caso 1 | Usar "programada" en todas. |
| La deuda queda "saldada", pero el estado de pago es "pagada". | HU-12 caso 2 | Usar "pagada". |
| El caso 1 crea la atención al asignar el turno y el caso 4 al pasar a consulta; además, "en espera" es un estado del turno, no de la atención. | HU-09 | En el caso 1 se crea el turno "en espera"; la atención se crea solo en el caso 4. |
| El caso 3 trata de la hora de fin de la atención, no de las deudas. | HU-12 caso 3 | Pasa a HU-25 como caso 2. |
| La historia solo cubría el registro del paciente y el enunciado pide el CRUD de las entidades principales. | HU-05 | Se agregó el caso 6: corregir los datos, la categoría o el codeudor de un paciente ya registrado. |
| El texto de HU-17 dice que el rol se define "por su tipo de empleado". | HU-17 caso 1 | Cambiar por "el administrador le asigna exactamente un rol" (corrección 4). |
| Faltaban relaciones en la tabla 3.4: SUPERVISA, MEDICO–ESPECIALIDAD (N:M), TIENE_HORARIO, PACIENTE AFILIADO–ASEGURADORA, EMPLEADO–USUARIO. | Sección 3.4 | Se agregaron con su cardinalidad y participación. |
| SE_AFILIA (PACIENTE–CONVENIO) es N:M, pero cada paciente de convenio tiene un solo convenio. | Sección 3.4 | Pasa a PERTENECE_CONVENIO, entre el subtipo PACIENTE_CONVENIO y CONVENIO, N:1. |
| RECEPCIONISTA, ADMINISTRADOR y TIPO_PACIENTE seguían en la tabla de entidades y en la jerarquía. | Secciones 3.3 y 3.5 | Se quitaron y se describe la especialización de PACIENTE (corrección 3). |
| El MER tenía ESTADO_CITA y DETALLE_FACTURA, pero el esquema usa un CHECK en `cita.estado` y la tabla `cargo`. | Sección 3.3 frente a `bd/ESQUEMA.md` | El MER quedó igual al esquema: `estado` es atributo de CITA y CARGO es la entidad que guarda los servicios de la atención. |

## 3. Cómo quedó el SQL después de las correcciones

Los scripts de `bd/` ya incluyen las cinco correcciones: 23 tablas, 5 vistas, los datos de prueba y las 98 consultas que usan los DAO. El orden para crear la base desde cero es `01_ddl.sql`, `04_vistas.sql` y `02_datos_prueba.sql`.

El texto corregido de las secciones 3.3, 3.4 y 3.5 y el diccionario de datos (3.6) están en el documento "Entrega 1 corregida".
