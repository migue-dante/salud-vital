package servicio;

import config.ModoDatos;
import dao.ReporteDAO;
import modelo.TablaReporte;
import modelo.TipoReporte;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Contrato 3: reportes de dirección (HU-18 a HU-24). Los filtros van por nombre:
 * "desde", "hasta" (LocalDate), "documento" (String), "idEspecialidad" (Integer), "anio", "mes", "limite" (Integer).
 */
public class ReporteService {

    private static final boolean DATOS_DE_MENTIRA = ModoDatos.DATOS_DE_MENTIRA;   // un solo interruptor: config/ModoDatos

    private final ReporteDAO reporteDAO = new ReporteDAO();

    public TablaReporte ejecutar(TipoReporte tipo, Map<String, Object> filtros) throws SQLException {
        if (!DATOS_DE_MENTIRA) {
            Map<String, Object> f = filtros;
            Object[] parametros;
            switch (tipo) {                                    // en el orden de cada ficha de ReporteDAO
                case SERVICIOS_DISPONIBLES:
                    parametros = new Object[]{f.get("idEspecialidad")};
                    break;
                case CITAS_PACIENTE:
                    parametros = new Object[]{f.get("documento"), f.get("desde"), f.get("hasta")};
                    break;
                case INGRESOS_MENSUALES:
                    parametros = new Object[]{f.get("anio"), f.get("mes")};
                    break;
                case OCUPACION_MEDICOS:
                case TASA_CANCELACION:
                    parametros = new Object[]{f.get("desde"), f.get("hasta"), f.get("idEspecialidad")};
                    break;
                case SERVICIOS_MAS_SOLICITADOS:
                    parametros = new Object[]{f.get("desde"), f.get("hasta"), f.get("limite")};
                    break;
                case DEUDAS_PENDIENTES:
                    parametros = new Object[]{};
                    break;
                default:
                    throw new IllegalArgumentException("Reporte desconocido: " + tipo);
            }
            return reporteDAO.consultar(tipo, parametros);
        }
        // DATOS DE MENTIRA: tablas fijas; los filtros no se aplican.
        switch (tipo) {
            case SERVICIOS_DISPONIBLES:
                return new TablaReporte(
                        List.of("Tipo", "Nombre", "Detalle", "Precio"),
                        List.of(fila("Especialidad", "Medicina general", "Jorge I. Rendón, Paola A. Vélez", ""),
                                fila("Especialidad", "Pediatría", "Paola A. Vélez, Santiago Ospina", ""),
                                fila("Servicio", "Laboratorio clínico", "Servicio adicional", "$ 35.000"),
                                fila("Servicio", "Radiografía", "Servicio adicional", "$ 60.000"),
                                fila("Servicio", "Vacuna", "Servicio adicional", "$ 10.000")));
            case CITAS_PACIENTE:
                return new TablaReporte(
                        List.of("Fecha", "Hora", "Médico", "Tipo de consulta", "Estado"),
                        List.of(fila("15/12/2026", "08:00", "Jorge Iván Rendón Castro", "Consulta general", "programada"),
                                fila("20/11/2026", "10:00", "Paola Andrea Vélez Ríos", "Consulta especializada", "finalizada"),
                                fila("02/10/2026", "09:30", "Jorge Iván Rendón Castro", "Consulta general", "cancelada")));
            case INGRESOS_MENSUALES:
                return new TablaReporte(
                        List.of("Servicio", "Cantidad", "Ingresos"),
                        List.of(fila("Laboratorio clínico", 38, "$ 1.330.000"),
                                fila("Radiografía", 14, "$ 840.000"),
                                fila("Electrocardiograma", 9, "$ 450.000"),
                                fila("Vacuna", 31, "$ 310.000"),
                                fila("Total", 92, "$ 2.930.000")));
            case OCUPACION_MEDICOS:
                return new TablaReporte(
                        List.of("Médico", "Especialidad", "Horas atendidas", "Horas de horario", "Ocupación"),
                        List.of(fila("Jorge Iván Rendón Castro", "Medicina general", "52,5", "70", "75 %"),
                                fila("Paola Andrea Vélez Ríos", "Pediatría", "30", "48", "62,5 %"),
                                fila("Santiago Ospina Mora", "Pediatría", "9", "16", "56,3 %")));
            case SERVICIOS_MAS_SOLICITADOS:
                return new TablaReporte(
                        List.of("Puesto", "Servicio", "Solicitudes"),
                        List.of(fila(1, "Laboratorio clínico", 38), fila(2, "Vacuna", 31), fila(3, "Radiografía", 14)));
            case TASA_CANCELACION:
                return new TablaReporte(
                        List.of("Grupo", "Citas", "Canceladas", "No asistió", "Tasa de cancelación"),
                        List.of(fila("Medicina general", 120, 9, 4, "7,5 %"),
                                fila("Pediatría", 64, 6, 2, "9,4 %"),
                                fila("Total", 184, 15, 6, "8,2 %")));
            case DEUDAS_PENDIENTES:
                return new TablaReporte(
                        List.of("Documento", "Paciente", "Factura", "Fecha", "Valor"),
                        List.of(fila("1112223334", "Ana María Torres Ruiz", "F-0005", "12/11/2026", "$ 36.000"),
                                fila("94512870", "Carlos Andrés Pérez Gómez", "F-0007", "28/11/2026", "$ 45.000"),
                                fila("", "Total adeudado", "", "", "$ 81.000")));
            default:
                throw new IllegalArgumentException("Reporte desconocido: " + tipo);
        }
    }

    private static Object[] fila(Object... valores) {
        return valores;
    }
}
