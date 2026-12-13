# Pantallas de Salud Vital

Guía corta para quien toque `src/vista`. Las 13 pantallas siguen los mockups y las historias de usuario corregidas:

- Mockups navegables (13 pantallas): https://claude.ai/artifact/CccPnKiivw9ZK91gyma63G
- Historias de usuario corregidas, por perfil: https://claude.ai/artifact/Wv4JhtV69LkenoyfKMqsNG
- Capturas de cómo se ven hoy en Java: carpeta [`docs/capturas`](capturas)

Todas las pantallas funcionan ya con **datos de mentira** (los servicios devuelven datos fijos). Cuando llegue el SQL del equipo se cambia solo el interior de cada método del servicio; las pantallas no se tocan.

## 1. Qué pantalla cubre cada historia

| Perfil | Pantalla (menú) | Clase | Historias | Servicios que usa |
|---|---|---|---|---|
| Todos | Login | `vista/LoginFrame` | HU-01 | `UsuarioService.login` |
| Recepción | Pacientes | `recepcion/PacientesPanel` | HU-05 | `PacienteService.buscar`, `buscarPorDocumento`, `registrar`; `ConvenioService.listarVigentes` |
| Recepción | Disponibilidad | `recepcion/DisponibilidadPanel` | HU-02 | `MedicoService.disponibles` |
| Recepción | Costos | `recepcion/CostosPanel` | HU-03, HU-04 | `ConvenioService.listar`, `descuentos`; `CostoService.calcular` |
| Recepción | Citas | `recepcion/CitasPanel` | HU-06, HU-07, HU-08 | `CitaService.agendar`, `cancelar`, `registrarLlegada`, `marcarNoAsistio`, `citasDelDia`, `deudaPendiente` |
| Recepción | Turnos | `recepcion/TurnosPanel` | HU-09 | `TurnoService.medicoLibreAhora`, `asignar`, `delDia`, `iniciarAtencion`, `cancelar` |
| Recepción | Atención y caja | `recepcion/AtencionPanel` | HU-10, HU-11, HU-12 | `AtencionService.cargos`, `agregarCargo`, `registrarFin`; `FacturaService.generarFactura`, `pendientes`, `registrarPago` |
| Administración | Médicos | `admin/MedicosPanel` | HU-16 | `MedicoService.listar`, `cargar`, `guardar`, `citasAfectadas`, `cambiarActivo` |
| Administración | Catálogos | `admin/CatalogosPanel` | HU-15 | `CatalogoService.listar`, `guardar`, `cambiarActivo` |
| Administración | Tarifas | `admin/TarifasPanel` | HU-13 | `CatalogoService.actualizarCosto` |
| Administración | Convenios | `admin/ConveniosPanel` | HU-14 | `ConvenioService.listar`, `descuentos`, `guardar` |
| Administración | Usuarios | `admin/UsuariosPanel` | HU-17 | `UsuarioService.listar`, `empleadosSinUsuario`, `crear`, `cambiarActivo` |
| Dirección | Reportes | `direccion/ReportesPanel` | HU-18 a HU-24 | `ReporteService.ejecutar` |

Las pantallas se conectan entre sí en `MainFrame`: desde Disponibilidad se abre Citas con la franja ya elegida, desde Costos se va a Pacientes si el documento no existe y desde Turnos se pasa a Atención y caja.

## 2. Piezas comunes (`vista/comun`)

| Clase | Para qué |
|---|---|
| `Estilos` | Colores del mockup, tipografía, tarjetas, campos con la etiqueta encima, dos columnas, scroll vertical |
| `Pantalla` | Base de cada pantalla: título, subtítulo y `alMostrar()` (se llama cada vez que se abre desde el menú) |
| `Boton` | Botones primario (verde), secundario (borde), oscuro (azul), peligro (rojo) y de menú |
| `BotonHora` | Botón redondo para elegir una hora libre |
| `Segmentado` | Opciones pegadas donde solo una queda marcada (categoría, método de pago, pestañas de catálogos) |
| `Chip`, `ChipRenderer` | Etiquetas de color para estados y categorías, también dentro de tablas |
| `Aviso` | Mensaje de éxito, alerta, error o información dentro de la pantalla |
| `TablaHelper` | Tablas de solo lectura con el estilo del mockup, anchos de columna y fila elegida |
| `BarraDelgada` | Barra de desplazamiento delgada (la de Nimbus es gruesa) |
| `SegundoPlano` | Corre la llamada al servicio fuera del hilo de la interfaz y muestra los errores |

## 3. Cómo se escribe una acción

Todas las pantallas hacen lo mismo: validar lo que se escribió, llamar al servicio en segundo plano y pintar el resultado.

```java
SegundoPlano.ejecutar(this, () -> citas.agendar(nueva), idCita -> {
    aviso.exito("Cita agendada.");
    cargarDia();
});
```

- Si el servicio lanza `IllegalArgumentException`, el mensaje es una regla del negocio y se le muestra tal cual al usuario.
- Si lanza `SQLException`, `MensajesBD` lo traduce (llave repetida, FK, CHECK...).
- `PacientesPanel.buscar()` tiene la versión larga con `SwingWorker`, para que se vea qué hace `SegundoPlano` por dentro.

## 4. Probar sin base de datos

Usuarios de prueba: `recepcion`, `admin` o `director`, clave `1234`. Documentos de pacientes de prueba: `1112223334`, `94512870` (convenio, con deuda), `1006543210`, `29876123`, `1144098765`.
