# Salud Vital · Proyecto final de Bases de Datos

Aplicación de escritorio para el Centro Médico Salud Vital: Java Swing + JDBC + PostgreSQL 15 o superior, sin ORM.
Universidad del Valle, sede Tuluá · Grupo 2 (grupo 50).

| Integrante | Rol | Carpetas |
| --- | --- | --- |
| Miguel Ángel Marín | Backend Java e integración | `src/config`, `src/seguridad`, `src/modelo`, `src/dao`, `src/servicio`, `src/util` |
| Juan Márquez | Pantallas Swing y documento final | `src/vista`, `docs` |
| Juan Pablo Pillimue | Modelo y base de datos | `bd/01_ddl.sql`, `bd/ESQUEMA.md`, `docs` |
| Kevin López | Consultas SQL, datos de prueba y video | `bd/02_datos_prueba.sql`, `bd/03_consultas.sql`, `bd/04_vistas.sql`, `bd/CATALOGO.md` |

## 1. Requisitos (todos la misma versión)

- JDK 21 o superior.
- PostgreSQL 15 o superior con pgAdmin 4.
- Git.
- VS Code con la extensión **Extension Pack for Java** (Microsoft).

## 2. Instalación

1. Clonar el repositorio y abrir la carpeta `salud-vital` en VS Code.
2. El driver de PostgreSQL ya viene en `lib/` (`postgresql-42.7.15.jar`): no hay que descargar nada.
3. En pgAdmin, crear la base `salud_vital` y correr en el Query Tool, en este orden: `bd/01_ddl.sql` (tablas), `bd/04_vistas.sql` (vistas) y `bd/02_datos_prueba.sql` (datos). Se pueden volver a correr cuando se quiera: el 01 borra todo primero. Las fechas de los datos son relativas al día en que se corren, así que antes del video o de la sustentación conviene correr los tres otra vez. Es mejor hacerlo entre semana: las citas pasadas siempre caen en días en que el médico atiende, pero las de hoy quedan en sábado o domingo si se corre ese día.
4. Copiar `.vscode/launch.json.ejemplo` como `.vscode/launch.json` y poner la contraseña de su PostgreSQL. Ese archivo **no** se sube al repositorio (está en `.gitignore`).
    - Otra opción, que sirve igual en VS Code y en la terminal: copiar `bd.properties.ejemplo` como `bd.properties` (en la carpeta del proyecto) y poner ahí la contraseña. Tampoco se sube. Si existen las variables de entorno, mandan ellas.
5. En la pestaña *Run and Debug* de VS Code, ejecutar **Prueba de conexión**. Debe decir `Conexión exitosa a PostgreSQL`. Después compara la base con `bd/ESQUEMA.md` y dice, tabla por tabla, si está `ok`, si falta o qué columnas faltan o sobran, y si están las 5 vistas (lo hace con los metadatos de JDBC, sin SQL). Debe terminar en `23 de 23 tablas` y `5 de 5 vistas`.
6. Ejecutar **Salud Vital**.

La base no se sube al repositorio: lo que se sube son los scripts. Cada PC los corre una vez y queda con las mismas tablas y los mismos datos. Lo que se guarde después desde la aplicación queda solo en el PostgreSQL de ese PC.

Usuarios de `bd/02_datos_prueba.sql` (la clave de todos es `1234`):

| Usuario | Perfil |
| --- | --- |
| `recepcion` | Recepcionista |
| `admin` | Administrador |
| `director` | Dirección |
| `olenis` | Recepcionista desactivado: no puede entrar (HU-01) |

### Compilar y ejecutar desde la terminal

Primero se crea la base con los tres scripts (paso 3) y se copia `bd.properties.ejemplo` como `bd.properties` con la contraseña de su PostgreSQL (paso 4). Los comandos se corren dentro de la carpeta `salud-vital`.

**Windows (PowerShell)**

```powershell
Copy-Item bd.properties.ejemplo bd.properties
```

```powershell
notepad bd.properties
```

```powershell
javac -encoding UTF-8 -d bin (Get-ChildItem -Path src -Recurse -Filter *.java).FullName
```

```powershell
java -cp "bin;lib/*" app.PruebaConexion
```

```powershell
java -cp "bin;lib/*" app.Main
```

**Linux**

```bash
cp bd.properties.ejemplo bd.properties
```

```bash
nano bd.properties
```

```bash
javac -encoding UTF-8 -d bin $(find src -name "*.java")
```

```bash
java -cp "bin:lib/*" app.PruebaConexion
```

```bash
java -cp "bin:lib/*" app.Main
```

La única diferencia al ejecutar es el separador del classpath: `;` en Windows y `:` en Linux.

## 3. Estructura

```text
salud-vital/
├── bd/            01_ddl.sql (23 tablas), 04_vistas.sql, 02_datos_prueba.sql, 03_consultas.sql (las 98 consultas comentadas) + ESQUEMA.md (contrato 1) + CATALOGO.md (contrato 2)
├── docs/          PANTALLAS.md (historia → pantalla → clase), capturas y CORRECCIONES_ENTREGA1.md (nota de cambios)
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

Transacciones: todo lo que escribe en más de una tabla va con `setAutoCommit(false)`, `commit` y `rollback` (agendar cita, registrar llegada, pasar turno a consulta, asignar turno, cargar servicio, facturar, registrar y editar paciente, guardar médico y guardar convenio).

## 5. Reglas

- Nadie sube directo a `main`: cada tarea en su rama (`feature/pacientes`, `bd/ddl`, `sql/reportes`) y entra por Pull Request revisado por otra persona.
- Commits pequeños todos los días, con mensajes claros en español.
- Siempre `PreparedStatement` con `?`; nunca concatenar lo que escribe el usuario en un SQL.
- Las contraseñas nunca van al repositorio.
- Un cambio de nombre de tabla, columna o método se avisa en el grupo antes de hacerlo.
