# Pantallas de Salud Vital

Guía corta para quien toque `src/vista` o `src/controlador`. Las 13 pantallas siguen los mockups y las historias de usuario corregidas:

- Mockups navegables (13 pantallas): https://claude.ai/artifact/CccPnKiivw9ZK91gyma63G
- Historias de usuario corregidas, por perfil: https://claude.ai/artifact/Wv4JhtV69LkenoyfKMqsNG
- Capturas de cómo se ven hoy en Java: carpeta [`docs/capturas`](capturas)

Todas las pantallas leen y guardan en **PostgreSQL**: el controlador llama al servicio, el servicio al DAO y el DAO corre la consulta de `bd/03_consultas.sql` con el mismo ID. Las vistas y los controladores no tienen SQL.

Cada pantalla está en **MVC, como en el curso de Eventos**:

- **Vista** (`src/vista`): solo arma los componentes y tiene getters (`getBtnGuardar()`, `getTxtDocumento()`...) y métodos para mostrar datos (`mostrarPaciente(...)`, `limpiarFormulario()`). No llama servicios ni escucha eventos.
- **Controlador** (`src/controlador`): `implements ActionListener` (y `ListSelectionListener` o `ChangeListener` si la pantalla tiene tabla o fecha). En el constructor se registra en los botones de la vista y en `actionPerformed` pregunta con `e.getSource()` cuál se pulsó.
- **Modelo** (`src/servicio` + `src/modelo`): los servicios y las clases de datos con getters.

Sin programación funcional ni concurrente: nada de lambdas, `::`, streams, `Optional`, `SwingWorker`, `invokeLater` ni hilos. Las llamadas al servicio se hacen directo dentro del controlador.

## 1. Qué pantalla cubre cada historia

| Perfil | Pantalla (menú) | Vista | Controlador | Historias | Servicios que usa |
|---|---|---|---|---|---|
| Todos | Login | `vista/LoginFrame` | `ControladorLogin` | HU-01 | `UsuarioService.login` |
| Recepción | Pacientes | `recepcion/PacientesPanel` | `ControladorPacientes` | HU-05 | `PacienteService.buscar`, `buscarPorDocumento`, `registrar`, `cargar`, `buscarPorId`, `actualizar`; `ConvenioService.listarVigentes` |
| Recepción | Disponibilidad | `recepcion/DisponibilidadPanel` | `ControladorDisponibilidad` | HU-02 | `MedicoService.disponibles` |
| Recepción | Costos | `recepcion/CostosPanel` | `ControladorCostos` | HU-03, HU-04 | `ConvenioService.listar`, `descuentos`; `CostoService.calcular` |
| Recepción | Citas | `recepcion/CitasPanel` | `ControladorCitas` | HU-06, HU-07, HU-08 | `CitaService.agendar`, `cancelar`, `registrarLlegada`, `marcarNoAsistio`, `citasDelDia`, `deudaPendiente` |
| Recepción | Turnos | `recepcion/TurnosPanel` | `ControladorTurnos` | HU-09 | `TurnoService.medicoLibreAhora`, `asignar`, `delDia`, `iniciarAtencion`, `cancelar` |
| Recepción | Atención y caja | `recepcion/AtencionPanel` | `ControladorAtencion` | HU-10, HU-11, HU-12, HU-25 | `AtencionService.cargos`, `agregarCargo`, `registrarFin`; `FacturaService.generarFactura`, `pendientes`, `registrarPago` |
| Administración | Médicos | `admin/MedicosPanel` | `ControladorMedicos` | HU-16 | `MedicoService.listar`, `cargar`, `guardar`, `citasAfectadas`, `cambiarActivo` |
| Administración | Catálogos | `admin/CatalogosPanel` | `ControladorCatalogos` | HU-15 | `CatalogoService.listar`, `guardar`, `cambiarActivo` |
| Administración | Tarifas | `admin/TarifasPanel` | `ControladorTarifas` | HU-13 | `CatalogoService.actualizarCosto` |
| Administración | Convenios | `admin/ConveniosPanel` | `ControladorConvenios` | HU-14 | `ConvenioService.listar`, `descuentos`, `guardar` |
| Administración | Usuarios | `admin/UsuariosPanel` | `ControladorUsuarios` | HU-17 | `UsuarioService.listar`, `empleadosSinUsuario`, `crear`, `cambiarActivo` |
| Dirección | Reportes | `direccion/ReportesPanel` | `ControladorReportes` | HU-18 a HU-24 | `ReporteService.ejecutar` |

`ControladorPrincipal` arma el menú del perfil (vista `MainFrame`), crea la vista y el controlador de cada pantalla y las conecta: desde Disponibilidad se abre Citas con la franja ya elegida (`irACitas`), desde Costos se va a Pacientes si el documento no existe y desde Turnos se pasa a Atención y caja (`mostrar`). Catálogos tiene además un `ControladorPestanaCatalogo` por pestaña.

## 2. Piezas comunes (`vista/comun`)

| Clase | Para qué |
|---|---|
| `Estilos` | Colores del mockup, tipografía, tarjetas, campos con la etiqueta encima, dos columnas, scroll vertical |
| `Pantalla` | Base de cada pantalla: título y subtítulo. Al abrirla desde el menú se llama `alMostrar()` de su controlador (`ControladorPantalla`) |
| `Boton` | Botones primario (verde), secundario (borde), oscuro (azul), peligro (rojo) y de menú |
| `BotonHora` | Botón redondo para elegir una hora libre |
| `Segmentado` | Opciones pegadas donde solo una queda marcada (categoría, método de pago, pestañas de catálogos) |
| `Chip`, `ChipRenderer` | Etiquetas de color para estados y categorías, también dentro de tablas |
| `Aviso` | Mensaje de éxito, alerta, error o información dentro de la pantalla |
| `TablaHelper` | Tablas de solo lectura con el estilo del mockup, anchos de columna y fila elegida |
| `BarraDelgada` | Barra de desplazamiento delgada (la de Nimbus es gruesa) |
| `CampoFecha` | Fecha con flechas o escrita (JSpinner); el controlador la escucha con `addChangeListener` |
| `MensajeError` | Muestra un error de la base o del negocio con un mensaje entendible |

## 3. Cómo se escribe una acción

El controlador valida lo que se escribió, llama al servicio y le dice a la vista qué mostrar:

```java
@Override
public void actionPerformed(ActionEvent e) {
    if (e.getSource() == vista.getBtnAgendar()) {
        agendar();
    }
}

private void agendar() {
    // ... validar los campos de la vista ...
    try {
        modelo.agendar(nueva);
    } catch (SQLException | IllegalArgumentException ex) {
        MensajeError.mostrar(vista, ex);
        return;
    }
    vista.getAvisoAgendar().exito("Cita agendada.");
    cargarDia();
}
```

- Si el servicio lanza `IllegalArgumentException`, el mensaje es una regla del negocio y se le muestra tal cual al usuario.
- Si lanza `SQLException`, `MensajesBD` lo traduce (llave repetida, FK, CHECK...).
- Los botones que se crean mientras el programa corre (las horas libres) los devuelve la vista en una lista; el controlador se registra en cada uno y con `indexOf(e.getSource())` sabe cuál fue.

## 4. Datos para probar

Usuarios de prueba: `recepcion`, `admin` o `director`, clave `1234`. Documentos de pacientes de prueba: `1112223334`, `94512870` (convenio, con deuda), `1006543210`, `29876123`, `1144098765`.

Para revisar pantallas en un PC sin PostgreSQL, cambiar `DATOS_DE_MENTIRA` a `true` en `src/config/ModoDatos.java` y dejarlo otra vez en `false` antes de subir cambios.
