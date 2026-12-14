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
5. En la pestaña *Run and Debug* de VS Code, ejecutar **Prueba de conexión**. Debe decir `Conexión exitosa a PostgreSQL`.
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
├── bd/            SQL escrito a mano por el equipo + ESQUEMA.md (contrato 1) + CATALOGO.md (contrato 2)
├── docs/          MER, mockups, PDF, manual; PANTALLAS.md, capturas y CORRECCIONES_ENTREGA1.md (nota de cambios)
├── lib/           driver pgJDBC
└── src/
    ├── app/       Main y PruebaConexion
    ├── config/    ConexionBD (lee las variables de entorno)
    ├── seguridad/ Sesion, Rol, PasswordUtil, GenerarHash
    ├── modelo/    clases de datos (records) y enums
    ├── dao/       una clase por tema; el SQL va en constantes /* SQL DEL EQUIPO */
    ├── servicio/  contrato 3: los métodos que llaman las pantallas
    ├── util/      MensajesBD, Validador, Formato (pesos y fechas)
    └── vista/     LoginFrame, MainFrame, las pantallas por perfil y comun/ (estilos del mockup)
```

## 4. Datos de mentira (stubs)

Los servicios de `src/servicio` ya tienen sus firmas definitivas (contrato 3) pero devuelven datos fijos, para que las pantallas se construyan sin esperar la base. Cuando Kevin entrega una consulta, Miguel la pega en el DAO y cambia solo el interior del método. Los servicios con interruptor `DATOS_DE_MENTIRA` (`UsuarioService`, `PacienteService`, `CitaService`, `FacturaService`, `ReporteService`) se pasan a la base cambiándolo a `false`.

Para adaptar un DAO a lo que entregue el equipo:

1. Pegar la consulta de Kevin en su constante `SQL_...` (cada una tiene encima su ficha: parámetros en orden y columnas que devuelve).
2. Si la consulta devuelve otros nombres de columna o pide los parámetros en otro orden, se cambia solo el `rs.get...("columna")` o el `ps.set...(n, ...)` de ese método.
3. Las transacciones ya están armadas en `CitaService.agendar` y `FacturaService.generarFactura` (`setAutoCommit(false)`, `commit`, `rollback`); los demás servicios que escriban en varias tablas siguen ese mismo molde.

## 5. Reglas

- Nadie sube directo a `main`: cada tarea en su rama (`feature/pacientes`, `bd/ddl`, `sql/reportes`) y entra por Pull Request revisado por otra persona.
- Commits pequeños todos los días, con mensajes claros en español.
- Siempre `PreparedStatement` con `?`; nunca concatenar lo que escribe el usuario en un SQL.
- Las contraseñas nunca van al repositorio.
- Un cambio de nombre de tabla, columna o método se avisa en el grupo antes de hacerlo.
