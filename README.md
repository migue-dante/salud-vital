# SALUD-VITAL-BD-
Sistema de BD para Centro Médico Con interfaz
# Salud Vital · Proyecto final de Bases de Datos

Aplicación de escritorio para el Centro Médico Salud Vital: Java Swing + JDBC + PostgreSQL 15 o superior, sin ORM.
Universidad del Valle, sede Tuluá · Grupo 2 (grupo 50).

| Integrante | Rol | Carpetas |
| --- | --- | --- |
| Miguel Ángel Marín | Backend Java e integración | `src/config`, `src/seguridad`, `src/modelo`, `src/dao`, `src/servicio`, `src/util` |
| Juan Márquez | Pantallas Swing y documento final | `src/vista`, `docs` |
| Juan Pablo Pillimue | Modelo y base de datos | `bd/01_ddl.sql`, `bd/ESQUEMA.md`, `docs` |
| Kevin López | Consultas SQL, datos de prueba y video | `bd/02_datos_prueba.sql`, `bd/03_consultas.sql`, `bd/04_vistas.sql`, `bd/CATALOGO.md` |

La guía completa (quién hace qué y cuándo) está en el documento "Salud Vital – Guía de arranque por integrante".

## 1. Requisitos (todos la misma versión)

- JDK 21 o superior.
- PostgreSQL 15 o superior con pgAdmin 4.
- Git.
- VS Code con la extensión **Extension Pack for Java** (Microsoft).

## 2. Instalación

1. Clonar el repositorio y abrir la carpeta `salud-vital` en VS Code.
2. Descargar el driver de PostgreSQL en `lib/` (instrucciones en `lib/LEEME.txt`).
3. En pgAdmin, crear la base `salud_vital`. Cuando existan, correr en el Query Tool, en este orden: `bd/01_ddl.sql`, `bd/02_datos_prueba.sql` y `bd/04_vistas.sql`.
4. Copiar `.vscode/launch.json.ejemplo` como `.vscode/launch.json` y poner la contraseña de su PostgreSQL. Ese archivo **no** se sube al repositorio (está en `.gitignore`).
   - Otra opción, que sirve igual en VS Code y en la terminal: copiar `bd.properties.ejemplo` como `bd.properties` (en la carpeta del proyecto) y poner ahí la contraseña. Tampoco se sube. Si existen las variables de entorno, mandan ellas.
5. En la pestaña *Run and Debug* de VS Code, ejecutar **Prueba de conexión**. Debe decir `Conexión exitosa a PostgreSQL`. Después compara la base con `bd/ESQUEMA.md` y dice, tabla por tabla, si está `ok`, si falta o qué columnas faltan o sobran (lo hace con los metadatos de JDBC, sin SQL).
6. Ejecutar **Salud Vital**.

Mientras `UsuarioService` esté con datos de mentira, se entra con cualquiera de estos usuarios y la clave `1234`:

| Usuario | Perfil |
| --- | --- |
| `recepcion` | Recepcionista |
| `admin` | Administrador |
| `director` | Dirección |

### Alternativa: compilar y ejecutar desde la terminal (Linux)

Compilar:

```bash
javac -encoding UTF-8 -d bin $(find src -name "*.java")
```

Definir las variables (cambiar la clave):

```bash
export SALUD_DB_URL=jdbc:postgresql://localhost:5432/salud_vital
```

```bash
export SALUD_DB_USER=postgres
```

```bash
export SALUD_DB_PASSWORD=su_clave
```

Ejecutar:

```bash
java -cp "bin:lib/*" app.Main
```

## 3. Estructura

```text
salud-vital/
├── bd/            SQL escrito a mano por el equipo + ESQUEMA.md (contrato 1: las 23 tablas) + CATALOGO.md (contrato 2)
├── docs/          MER, mockups, PDF, manual; PANTALLAS.md, capturas y CORRECCIONES_ENTREGA1.md (nota de cambios)
├── lib/           driver pgJDBC
└── src/
    ├── app/       Main y PruebaConexion
    ├── config/    ConexionBD (variables de entorno o bd.properties) y EsquemaEsperado (contrato 1 en Java)
    ├── seguridad/ Sesion, Rol, PasswordUtil, GenerarHash
    ├── modelo/    clases de datos (atributos privados y getters) y enums
    ├── dao/       una clase por tema; el SQL va en constantes /* SQL DEL EQUIPO */ y Sql.java avisa si falta
    ├── servicio/  contrato 3: los métodos que llaman los controladores (el modelo del MVC)
    ├── util/      MensajesBD, Validador, Formato (pesos y fechas)
    ├── controlador/ un controlador por pantalla (implements ActionListener) y ControladorPrincipal (menú)
    └── vista/     LoginFrame, MainFrame, las pantallas por perfil y comun/ (estilos del mockup); solo componentes y getters
```

## 4. Datos de mentira (stubs) y paso a la base

Los servicios de `src/servicio` ya tienen sus firmas definitivas (contrato 3). Cada uno tiene un interruptor `DATOS_DE_MENTIRA` al principio: con `true` devuelve datos fijos para que las pantallas funcionen sin base; con `false` llama a su DAO. Los 11 servicios ya tienen escrito el camino real (DAO, JDBC y transacciones); lo único que falta es el SQL del equipo en las constantes `SQL_...` de los DAO.

| Servicio | DAO | Consultas (bd/CATALOGO.md) |
| --- | --- | --- |
| UsuarioService | UsuarioDAO | SQL_USUARIO_* |
| PacienteService | PacienteDAO, PersonaDAO | SQL_PACIENTE_*, SQL_PERSONA_* |
| CitaService | CitaDAO, AtencionDAO, FacturaDAO | SQL_CITA_*, SQL_ATENCION_INSERTAR_CITA, SQL_FACTURA_DEUDA_TOTAL |
| TurnoService | TurnoDAO, AtencionDAO | SQL_TURNO_*, SQL_ATENCION_INSERTAR_TURNO |
| AtencionService | AtencionDAO | SQL_ATENCION_*, SQL_CARGO_INSERTAR |
| FacturaService | FacturaDAO | SQL_FACTURA_*, SQL_CITA_FINALIZAR |
| CatalogoService | CatalogoDAO | SQL_<CATÁLOGO>_LISTAR / INSERTAR / ACTUALIZAR / CAMBIAR_ACTIVO |
| ConvenioService | ConvenioDAO | SQL_CONVENIO_*, SQL_DESCUENTO_DEL_PACIENTE |
| CostoService | (usa CatalogoService y ConvenioService) | — |
| MedicoService | MedicoDAO, PersonaDAO | SQL_MEDICO_*, SQL_EMPLEADO_* |
| ReporteService | ReporteDAO | SQL_REP_* |

Para pasar un servicio a la base:

1. Correr la **Prueba de conexión** hasta que diga que las 23 tablas coinciden (o corregir los nombres que no coincidan en el DAO y en `src/config/EsquemaEsperado.java`).
2. Pegar la consulta de Kevin en su constante `SQL_...` (cada una tiene encima su ficha: parámetros en orden y columnas que devuelve).
3. Si la consulta devuelve otros nombres de columna o pide los parámetros en otro orden, se cambia solo el `rs.get...("columna")` o el `ps.set...(n, ...)` de ese método.
4. Cambiar `DATOS_DE_MENTIRA` a `false` en ese servicio. Si todavía falta alguna de sus consultas, la pantalla avisa "Falta pegar la consulta del equipo en ClaseDAO.metodo" en vez de fallar sin explicación (`dao/Sql.java`).

Transacciones: todo lo que escribe en más de una tabla va con `setAutoCommit(false)`, `commit` y `rollback` (agendar cita, registrar llegada, pasar turno a consulta, asignar turno, cargar servicio, facturar, registrar paciente, guardar médico y guardar convenio).

## 5. Reglas

- Nadie sube directo a `main`: cada tarea en su rama (`feature/pacientes`, `bd/ddl`, `sql/reportes`) y entra por Pull Request revisado por otra persona.
- Commits pequeños todos los días, con mensajes claros en español.
- Siempre `PreparedStatement` con `?`; nunca concatenar lo que escribe el usuario en un SQL.
- Las contraseñas nunca van al repositorio.
- Un cambio de nombre de tabla, columna o método se avisa en el grupo antes de hacerlo.
