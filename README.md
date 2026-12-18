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
3. En pgAdmin, crear la base `salud_vital` y correr en el Query Tool, en este orden: `bd/01_ddl.sql` (tablas), `bd/04_vistas.sql` (vistas) y `bd/02_datos_prueba.sql` (datos). Se pueden volver a correr cuando se quiera: el 01 borra todo primero. Las fechas de los datos son relativas al día en que se corren, así que antes del video o de la sustentación conviene correr los tres otra vez.
4. Copiar `.vscode/launch.json.ejemplo` como `.vscode/launch.json` y poner la contraseña de su PostgreSQL. Ese archivo **no** se sube al repositorio (está en `.gitignore`).
   - Otra opción, que sirve igual en VS Code y en la terminal: copiar `bd.properties.ejemplo` como `bd.properties` (en la carpeta del proyecto) y poner ahí la contraseña. Tampoco se sube. Si existen las variables de entorno, mandan ellas.
5. En la pestaña *Run and Debug* de VS Code, ejecutar **Prueba de conexión**. Debe decir `Conexión exitosa a PostgreSQL`. Después compara la base con `bd/ESQUEMA.md` y dice, tabla por tabla, si está `ok`, si falta o qué columnas faltan o sobran, y si están las 5 vistas (lo hace con los metadatos de JDBC, sin SQL). Debe terminar en `23 de 23 tablas` y `5 de 5 vistas`.
6. Ejecutar **Salud Vital**.

Usuarios de `bd/02_datos_prueba.sql` (la clave de todos es `1234`; con datos de mentira también sirven):

| Usuario | Perfil |
| --- | --- |
| `recepcion` | Recepcionista |
| `admin` | Administrador |
| `director` | Dirección |
| `olenis` | Recepcionista desactivado: no puede entrar (HU-01) |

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
├── bd/            01_ddl.sql (23 tablas), 04_vistas.sql, 02_datos_prueba.sql, 03_consultas.sql (las 90 consultas comentadas) + ESQUEMA.md (contrato 1) + CATALOGO.md (contrato 2)
├── docs/          MER, mockups, PDF, manual; PANTALLAS.md, capturas y CORRECCIONES_ENTREGA1.md (nota de cambios)
├── lib/           driver pgJDBC
└── src/
    ├── app/       Main y PruebaConexion
    ├── config/    ConexionBD (variables de entorno o bd.properties), EsquemaEsperado (contrato 1 en Java) y ModoDatos (interruptor de datos de mentira)
    ├── seguridad/ Sesion, Rol, PasswordUtil, GenerarHash
    ├── modelo/    clases de datos (atributos privados y getters) y enums
    ├── dao/       una clase por tema; cada consulta es una constante SQL_... igual a la de bd/03_consultas.sql
    ├── servicio/  contrato 3: los métodos que llaman los controladores (el modelo del MVC)
    ├── util/      MensajesBD, Validador, Formato (pesos y fechas)
    ├── controlador/ un controlador por pantalla (implements ActionListener) y ControladorPrincipal (menú)
    └── vista/     LoginFrame, MainFrame, las pantallas por perfil y comun/ (estilos del mockup); solo componentes y getters
```

## 4. La base y los datos de mentira

Los 10 servicios de `src/servicio` que leen o escriben datos usan PostgreSQL: cada método llama a su DAO y el DAO corre la consulta de `bd/03_consultas.sql` con el mismo ID (la ficha de cada una está en `bd/CATALOGO.md`).

| Servicio | DAO | Consultas |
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

**Sin PostgreSQL** (por ejemplo, para revisar pantallas en otro PC): cambiar `DATOS_DE_MENTIRA` a `true` en `src/config/ModoDatos.java`. Es un solo interruptor para toda la aplicación; los servicios devuelven datos fijos en memoria y lo que se guarda se pierde al cerrar. Antes de subir cambios, dejarlo otra vez en `false`.

Si se cambia una consulta, se cambia igual en `bd/03_consultas.sql` y en la constante del DAO. Si devuelve otros nombres de columna o pide los parámetros en otro orden, se ajusta el `rs.get...("columna")` o el `ps.set...(n, ...)` de ese método.

Transacciones: todo lo que escribe en más de una tabla va con `setAutoCommit(false)`, `commit` y `rollback` (agendar cita, registrar llegada, pasar turno a consulta, asignar turno, cargar servicio, facturar, registrar paciente, guardar médico y guardar convenio).

## 5. Reglas

- Nadie sube directo a `main`: cada tarea en su rama (`feature/pacientes`, `bd/ddl`, `sql/reportes`) y entra por Pull Request revisado por otra persona.
- Commits pequeños todos los días, con mensajes claros en español.
- Siempre `PreparedStatement` con `?`; nunca concatenar lo que escribe el usuario en un SQL.
- Las contraseñas nunca van al repositorio.
- Un cambio de nombre de tabla, columna o método se avisa en el grupo antes de hacerlo.
