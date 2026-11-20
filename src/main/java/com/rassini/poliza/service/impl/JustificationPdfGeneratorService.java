package com.rassini.poliza.service.impl;

import com.rassini.poliza.entity.BitacoraAprobacionNegocio;
import com.rassini.poliza.entity.CotizacionProveedor;
import com.rassini.poliza.entity.PartidaPresupuestal;
import com.rassini.poliza.entity.RequisicionEvaluacion;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Servicio generador del "Formato Justificación de Proveedor (PDF)" conforme a la especificación PDF 1.4 estándar,
 * sin dependencias externas adicionales, garantizando portabilidad total.
 */
@Service
public class JustificationPdfGeneratorService {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public byte[] generarFormatoJustificacionPdf(RequisicionEvaluacion req,
                                                 List<CotizacionProveedor> cotizaciones,
                                                 PartidaPresupuestal partida,
                                                 List<BitacoraAprobacionNegocio> bitacora) {
        List<PdfLine> lines = new ArrayList<>();

        lines.add(new PdfLine(true, 13, "MANUFACTURAS RASSINI - POLIZA ELECTRONICA"));
        lines.add(new PdfLine(true, 11, "FORMATO DE JUSTIFICACION Y EVALUACION DE PROVEEDORES"));
        lines.add(new PdfLine(false, 9, "------------------------------------------------------------------------------------------------------------"));

        lines.add(new PdfLine(true, 10, "1. DATOS GENERALES DE LA REQUISICION"));
        lines.add(new PdfLine(false, 9, "Folio Requisicion: " + safe(req.getFolio())
                + "   |   Centro de Costos: " + safe(req.getCentroCostoClave())
                + "   |   Solicitante: " + safe(req.getSolicitanteUsername())));
        lines.add(new PdfLine(false, 9, "Instancia Workflow BPMN: " + safe(req.getProcessInstanceId())
                + "   |   Estatus: " + safe(req.getEstatusGlobal())));
        lines.add(new PdfLine(false, 9, "Necesidad: " + safe(req.getTituloNecesidad())));
        lines.add(new PdfLine(false, 9, "Alcance: " + truncate(safe(req.getAlcanceTecnico()), 95)));

        lines.add(new PdfLine(true, 10, "2. MODALIDAD DE EVALUACION Y SELECCION ECONOMICA"));
        if (Boolean.TRUE.equals(req.getExisteContrato())) {
            lines.add(new PdfLine(false, 9, "Modalidad: CONTRATO VIGENTE (" + safe(req.getContratoNumero()) + ")"));
            lines.add(new PdfLine(false, 9, "Proveedor: " + safe(req.getContratoProveedorNombre())
                    + " (RFC: " + safe(req.getContratoRfc()) + ")"));
            lines.add(new PdfLine(false, 9, "Precio Contrato: $" + safe(req.getContratoPrecio()) + " " + safe(req.getMoneda())
                    + "   |   IVA: $" + safe(req.getContratoMontoIva())
                    + "   |   Credito: " + safe(req.getContratoDiasCredito()) + " dias"));
            lines.add(new PdfLine(false, 9, "Condiciones Comerciales: " + truncate(safe(req.getContratoCondicionesComerciales()), 90)));
        } else {
            lines.add(new PdfLine(false, 9, "Modalidad: EVALUACION COMPARATIVA DE COTIZACIONES ("
                    + cotizaciones.size() + " cotizaciones evaluadas)"));
            if (!Boolean.TRUE.equals(req.getExistenTresCotizaciones()) && req.getJustificacionExcepcion() != null) {
                lines.add(new PdfLine(false, 9, "Justificacion de Excepcion (<3 cotizaciones): "
                        + truncate(safe(req.getJustificacionExcepcion()), 85)));
            }
            for (CotizacionProveedor c : cotizaciones) {
                String mark = Boolean.TRUE.equals(c.getSeleccionada()) ? "[SELECCIONADO] " : "[COTIZADO] ";
                lines.add(new PdfLine(Boolean.TRUE.equals(c.getSeleccionada()), 9,
                        mark + truncate(safe(c.getProveedorNombre()), 38)
                                + " | RFC: " + safe(c.getRfc())
                                + " | Subtotal: $" + safe(c.getPrecio()) + " " + safe(c.getMoneda())
                                + " | Puntaje Total: " + safe(c.getPuntajeTotal())));
                lines.add(new PdfLine(false, 8,
                        "   Calidad Tec: " + safe(c.getCalidadTecnica())
                                + " | Cap. Operativa: " + safe(c.getCapacidadOperativa())
                                + " | Experiencia: " + safe(c.getExperiencia())
                                + " | Entrega: " + truncate(safe(c.getTiempoEntrega()), 28)));
            }
        }

        lines.add(new PdfLine(true, 10, "3. VALIDACION PRESUPUESTAL"));
        if (partida != null) {
            lines.add(new PdfLine(false, 9, "Partida: " + safe(partida.getClavePartida())
                    + " - " + truncate(safe(partida.getNombrePartida()), 55)));
            lines.add(new PdfLine(false, 9, "Asignado: $" + safe(partida.getMontoAsignado())
                    + "   |   Disponible previo: $" + safe(partida.getMontoDisponible())
                    + "   |   Monto Evaluado: $" + safe(req.getMontoEvaluado())));
        } else {
            lines.add(new PdfLine(false, 9, "Partida Presupuestal: " + safe(req.getPartidaPresupuestalClave())));
        }
        lines.add(new PdfLine(false, 9, "Requiere Autorizacion Especial por Exceso/Sin PPTO: "
                + (Boolean.TRUE.equals(req.getExcedeONoExistePpto()) ? "SI (Excepcion Presupuestal Autorizada)" : "NO (Dentro de Presupuesto)")));
        if (req.getJustificacionSeleccion() != null && !req.getJustificacionSeleccion().isBlank()) {
            lines.add(new PdfLine(false, 9, "Justificacion de Seleccion: " + truncate(safe(req.getJustificacionSeleccion()), 90)));
        }

        lines.add(new PdfLine(true, 10, "4. SELLOS ELECTRONICOS DE AUTORIZACION (WORKFLOW CORPORATIVO)"));
        if (bitacora == null || bitacora.isEmpty()) {
            lines.add(new PdfLine(false, 9, "Sin registros de bitacora."));
        } else {
            for (BitacoraAprobacionNegocio b : bitacora) {
                String fecha = b.getCreatedAt() != null ? b.getCreatedAt().format(DT_FMT) : "";
                lines.add(new PdfLine(false, 8,
                        "[" + fecha + "] " + safe(b.getNivelAutorizacion())
                                + " -> " + safe(b.getAccion())
                                + " por " + safe(b.getUsuarioUsername())
                                + " (" + truncate(safe(b.getComentario()), 45) + ")"));
            }
        }

        lines.add(new PdfLine(true, 9, "Documento generado automaticamente por Poliza Electronica Rassini - Valido para Generacion de OC."));

        return buildPdf14Document(lines);
    }

    private byte[] buildPdf14Document(List<PdfLine> lines) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n");
        float y = 740f;
        for (PdfLine line : lines) {
            if (y < 40f) break;
            String fontRef = line.bold ? "/F2" : "/F1";
            stream.append(fontRef).append(' ').append(line.size).append(" Tf\n");
            stream.append("1 0 0 1 45 ").append((int) y).append(" Tm\n");
            stream.append('(').append(escapePdfText(line.text)).append(") Tj\n");
            y -= (line.size + 6f);
        }
        stream.append("ET\n");
        byte[] contentBytes = stream.toString().getBytes(StandardCharsets.ISO_8859_1);

        StringBuilder pdf = new StringBuilder();
        pdf.append("%PDF-1.4\n");
        List<Integer> offsets = new ArrayList<>();

        // 1: Catalog
        offsets.add(pdf.length());
        pdf.append("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n");

        // 2: Pages
        offsets.add(pdf.length());
        pdf.append("2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n");

        // 3: Page
        offsets.add(pdf.length());
        pdf.append("3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] ")
                .append("/Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>\nendobj\n");

        // 4: Font Helvetica
        offsets.add(pdf.length());
        pdf.append("4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n");

        // 5: Font Helvetica-Bold
        offsets.add(pdf.length());
        pdf.append("5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n");

        // 6: Contents stream
        offsets.add(pdf.length());
        pdf.append("6 0 obj\n<< /Length ").append(contentBytes.length).append(" >>\nstream\n");
        pdf.append(new String(contentBytes, StandardCharsets.ISO_8859_1));
        pdf.append("endstream\nendobj\n");

        int xrefOffset = pdf.length();
        pdf.append("xref\n0 7\n0000000000 65535 f \n");
        for (int off : offsets) {
            pdf.append(String.format("%010d 00000 n \n", off));
        }
        pdf.append("trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n")
                .append(xrefOffset).append("\n%%EOF\n");

        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private String escapePdfText(String input) {
        if (input == null) return "";
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        String ascii = normalized.replaceAll("[^\\x20-\\x7E]", " ");
        return ascii.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private String safe(Object o) {
        return o == null ? "-" : String.valueOf(o);
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }

    private record PdfLine(boolean bold, int size, String text) {
    }
}
