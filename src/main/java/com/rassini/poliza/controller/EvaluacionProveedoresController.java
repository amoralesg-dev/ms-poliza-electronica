package com.rassini.poliza.controller;

import com.rassini.poliza.client.GraphiteSuppliersClient;
import com.rassini.poliza.client.WorkflowServiceClient;
import com.rassini.poliza.dto.*;
import com.rassini.poliza.entity.CentroCosto;
import com.rassini.poliza.entity.ExpedienteDocumento;
import com.rassini.poliza.entity.OutboxEvent;
import com.rassini.poliza.entity.PartidaPresupuestal;
import com.rassini.poliza.entity.ProveedorPotencial;
import com.rassini.poliza.entity.RequisicionEvaluacion;
import com.rassini.poliza.service.EvaluacionProveedoresService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/evaluacion-proveedores")
@RequiredArgsConstructor
@Tag(name = "Evaluación de Proveedores", description = "Endpoints de negocio para el proceso completo de Evaluación de Proveedores (Fase 1)")
public class EvaluacionProveedoresController {

    private final EvaluacionProveedoresService service;
    private final WorkflowServiceClient workflowClient;
    private final GraphiteSuppliersClient graphiteSuppliersClient;

    @Operation(summary = "Listar Centros de Costo activos")
    @GetMapping("/catalogos/centros-costo")
    @PreAuthorize("hasAnyAuthority('POLIZA_ACCESS','POLIZA_CATALOGOS_ADMIN')")
    public ResponseEntity<List<CentroCosto>> listarCentrosCosto() {
        return ResponseEntity.ok(service.listarCentrosCosto());
    }

    @Operation(summary = "Listar Partidas Presupuestales activas (opcionalmente por Centro de Costos)")
    @GetMapping("/catalogos/partidas-presupuestales")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_PARTIDA_SELECCIONAR','POLIZA_EV_PARTIDA_CREAR','POLIZA_CATALOGOS_ADMIN')")
    public ResponseEntity<List<PartidaPresupuestal>> listarPartidas(
            @RequestParam(required = false) String centroCostoClave) {
        return ResponseEntity.ok(service.listarPartidasPresupuestales(centroCostoClave));
    }

    @Operation(summary = "Consultar catálogo maestro de proveedores sincronizados desde graphite-client (solo lectura)")
    @GetMapping("/catalogos/proveedores-graphite")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_PROVEEDORES_IDENTIFICAR','POLIZA_CATALOGOS_ADMIN','POLIZA_ACCESS')")
    public ResponseEntity<Map<String, Object>> buscarProveedoresGraphite(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String businessUnitCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(graphiteSuppliersClient.searchSuppliers(q, businessUnitCode, page, size));
    }

    @Operation(summary = "Consultar detalle de un proveedor maestro en graphite-client por ID")
    @GetMapping("/catalogos/proveedores-graphite/{id}")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_PROVEEDORES_IDENTIFICAR','POLIZA_CATALOGOS_ADMIN','POLIZA_ACCESS')")
    public ResponseEntity<Map<String, Object>> obtenerProveedorGraphite(@PathVariable Long id) {
        return ResponseEntity.ok(graphiteSuppliersClient.getSupplierById(id));
    }

    @Operation(summary = "Listar Proveedores Potenciales")
    @GetMapping("/catalogos/proveedores-potenciales")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_PROVEEDORES_IDENTIFICAR','POLIZA_CATALOGOS_ADMIN','POLIZA_ACCESS')")
    public ResponseEntity<List<ProveedorPotencial>> listarProveedores() {
        return ResponseEntity.ok(service.listarProveedoresPotenciales());
    }

    @Operation(summary = "Registrar Proveedor Potencial (con referencias opcionales a Graphite/QAD sin duplicar catálogo)")
    @PostMapping("/catalogos/proveedores-potenciales")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_PROVEEDORES_IDENTIFICAR','POLIZA_CATALOGOS_ADMIN')")
    public ResponseEntity<ProveedorPotencial> registrarProveedor(
            @Valid @RequestBody CrearProveedorPotencialRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.registrarProveedorPotencial(request));
    }

    @Operation(summary = "Listar ejemplos de cotizaciones PDF reales disponibles en el workspace")
    @GetMapping("/catalogos/ejemplos-pdf")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_COTIZACION_CARGAR','POLIZA_ACCESS')")
    public ResponseEntity<List<String>> listarEjemplosPdf() {
        return ResponseEntity.ok(List.of(
                "040926 - Solcomp - Propuesta Final SDWAN Rassini CATO  V3.pdf",
                "2608RV041RASR3 - RASSINI C9410R Modulo UPoE & IOS Upgrade.pdf",
                "Propuesta RASSINI Sept 2026 .pdf",
                "Rassini PN propuesta de solucion Fortia 22_octubre_2026.pdf",
                "PTC_Rassini_Capacitacion Ciberseguridad IT-OT corporativo_Roue261104 ver 1.0.pdf"
        ));
    }

    @Operation(summary = "Listar requisiciones de evaluación de proveedores filtradas por alcance RBAC y criterios opcionales")
    @GetMapping("/requisiciones")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS')")
    public ResponseEntity<List<RequisicionEvaluacion>> listarRequisiciones(
            @RequestParam(required = false) String estatus,
            @RequestParam(required = false) String centroCostoClave,
            @RequestParam(required = false) String empresaCodigo) {
        return ResponseEntity.ok(service.listarRequisiciones(estatus, centroCostoClave, empresaCodigo));
    }

    @Operation(summary = "Obtener detalle integral de una requisición (con cotizaciones, presupuesto, bitácora y estado de workflow)")
    @GetMapping("/requisiciones/{id}")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS')")
    public ResponseEntity<RequisicionDetalleResponse> obtenerDetalle(@PathVariable Long id) {
        return ResponseEntity.ok(service.obtenerDetalleRequisicion(id));
    }

    @Operation(summary = "Listar documentos del expediente electrónico (TR-03) de una requisición")
    @GetMapping("/requisiciones/{id}/expediente")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS')")
    public ResponseEntity<List<ExpedienteDocumento>> listarExpediente(@PathVariable Long id) {
        return ResponseEntity.ok(service.listarDocumentosExpediente(id));
    }

    @Operation(summary = "Registrar referencia documental en el expediente electrónico (TR-03) de una requisición")
    @PostMapping("/requisiciones/{id}/expediente")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_CREAR','POLIZA_EV_COTIZACION_CARGAR')")
    public ResponseEntity<ExpedienteDocumento> registrarDocumentoExpediente(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarExpedienteDocumentoRequest request,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "system";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.registrarDocumentoExpediente(id, request, user));
    }

    @Operation(summary = "Listar justificaciones autorizadas (contrato interno D1 -> D2 para GENERACION_OC)")
    @GetMapping("/justificaciones")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS','POLIZA_OC_RECIBIR_JUSTIFICACION','POLIZA_SERVICE_INTERNAL')")
    public ResponseEntity<List<JustificacionAutorizadaDTO>> listarJustificaciones(
            @RequestParam(required = false) String estado) {
        return ResponseEntity.ok(service.listarJustificacionesAutorizadas(estado));
    }

    @Operation(summary = "Obtener justificación autorizada por ID de requisición (contrato interno D1 -> D2)")
    @GetMapping("/justificaciones/{id}")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS','POLIZA_OC_RECIBIR_JUSTIFICACION','POLIZA_SERVICE_INTERNAL')")
    public ResponseEntity<JustificacionAutorizadaDTO> obtenerJustificacion(@PathVariable Long id) {
        return ResponseEntity.ok(service.obtenerJustificacionAutorizada(id));
    }

    @Operation(summary = "Crear requisición (Identifica Necesidad + Define Alcance + Crea Requisición + Crea Registro en CC) e iniciar workflow BPMN")
    @PostMapping("/requisiciones")
    @PreAuthorize("hasAuthority('POLIZA_EV_REQUISICION_CREAR')")
    public ResponseEntity<RequisicionDetalleResponse> crearRequisicion(
            @Valid @RequestBody CrearRequisicionRequest request,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "salvador.cisneros";
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearRequisicionEIniciarFlujo(request, user));
    }

    @Operation(summary = "Extraer datos estructurados de un archivo PDF de Cotización o Contrato mediante OpenAI")
    @PostMapping(value = "/extraccion-ia/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('POLIZA_EV_COTIZACION_CARGAR')")
    public ResponseEntity<ExtraccionDocumentoIADTO> extraerPdfMultipart(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "COTIZACION") String tipoDocumento) throws IOException {
        return ResponseEntity.ok(service.extraerDatosPdf(file.getBytes(), file.getOriginalFilename(), tipoDocumento));
    }

    @Operation(summary = "Extraer datos estructurados desde una de las cotizaciones PDF reales de polizaElectronica/ejemplos cotizaciones")
    @PostMapping("/extraccion-ia/ejemplo")
    @PreAuthorize("hasAuthority('POLIZA_EV_COTIZACION_CARGAR')")
    public ResponseEntity<ExtraccionDocumentoIADTO> extraerEjemploReal(
            @RequestBody Map<String, String> body) throws IOException {
        String fileName = body.getOrDefault("fileName", "040926 - Solcomp - Propuesta Final SDWAN Rassini CATO  V3.pdf");
        String tipoDocumento = body.getOrDefault("tipoDocumento", "COTIZACION");
        Path samplePath = Paths.get("C:/workspace/polizaElectronica/ejemplos cotizaciones").resolve(fileName);
        byte[] pdfBytes = Files.exists(samplePath) ? Files.readAllBytes(samplePath) : new byte[0];
        return ResponseEntity.ok(service.extraerDatosPdf(pdfBytes, fileName, tipoDocumento));
    }

    @Operation(summary = "Registrar cotización extraída en la requisición")
    @PostMapping("/requisiciones/{id}/cotizaciones")
    @PreAuthorize("hasAuthority('POLIZA_EV_COTIZACION_CARGAR')")
    public ResponseEntity<RequisicionDetalleResponse> agregarCotizacion(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarCotizacionRequest request,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "salvador.cisneros";
        return ResponseEntity.status(HttpStatus.CREATED).body(service.agregarCotizacion(id, request, user));
    }

    @Operation(summary = "Registrar Justificación de Excepción cuando existen menos de 3 cotizaciones")
    @PostMapping("/requisiciones/{id}/justificacion-excepcion")
    @PreAuthorize("hasAuthority('POLIZA_EV_JUSTIFICACION_EXCEPCION')")
    public ResponseEntity<RequisicionDetalleResponse> registrarExcepcion(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "salvador.cisneros";
        return ResponseEntity.ok(service.registrarJustificacionExcepcion(id, body.get("justificacionExcepcion"), user));
    }

    @Operation(summary = "Completar datos técnicos (Calidad Técnica, Capacidad Operativa, Experiencia, Garantía) y generar Matriz Comparativa")
    @PostMapping("/requisiciones/{id}/matriz-comparativa")
    @PreAuthorize("hasAuthority('POLIZA_EV_DATOS_TECNICOS_CAPTURAR')")
    public ResponseEntity<RequisicionDetalleResponse> completarDatosYGenerarMatriz(
            @PathVariable Long id,
            @Valid @RequestBody List<CompletarDatosTecnicosRequest> evaluaciones,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "salvador.cisneros";
        return ResponseEntity.ok(service.completarDatosTecnicosYGenerarMatriz(id, evaluaciones, user));
    }

    @Operation(summary = "Seleccionar o crear Partida Presupuestal y evaluar suficiencia presupuestal (Excede o NO existe PPTO)")
    @PostMapping("/requisiciones/{id}/presupuesto")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_PARTIDA_SELECCIONAR','POLIZA_EV_PARTIDA_CREAR')")
    public ResponseEntity<RequisicionDetalleResponse> seleccionarPartidaPresupuestal(
            @PathVariable Long id,
            @RequestBody SeleccionarPartidaPptoRequest request,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "salvador.cisneros";
        return ResponseEntity.ok(service.seleccionarPartidaPresupuestal(id, request, user));
    }

    @Operation(summary = "Ejecutar autorización o rechazo (Autorización Especial, Jefe CC, Contraloría, Dirección)")
    @PostMapping("/requisiciones/{id}/autorizaciones")
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_AUT_ESPECIAL','POLIZA_EV_AUT_JEFE_CC','POLIZA_EV_AUT_CONTRALORIA','POLIZA_EV_AUT_DIRECCION')")
    public ResponseEntity<RequisicionDetalleResponse> ejecutarAutorizacion(
            @PathVariable Long id,
            @Valid @RequestBody EjecutarAutorizacionRequest request,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "marco.lopez";
        String roles = extractRolesCsv(authentication);
        return ResponseEntity.ok(service.ejecutarAutorizacion(id, request, user, roles));
    }

    @Operation(summary = "Descargar el Formato Oficial de Justificación de Proveedor en PDF")
    @GetMapping(value = "/requisiciones/{id}/justificacion-pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAuthority('POLIZA_EV_PDF_DESCARGAR')")
    public ResponseEntity<byte[]> descargarJustificacionPdf(@PathVariable Long id) {
        byte[] pdf = service.descargarFormatoJustificacionPdf(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"Justificacion_Proveedor_REQ_" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @Operation(summary = "Consultar bandeja de tareas pendientes en ms-workflow para el usuario actual")
    @GetMapping("/bandeja-tareas")
    @PreAuthorize("hasAuthority('POLIZA_BANDEJA_VER')")
    public ResponseEntity<List<Map<String, Object>>> consultarBandejaTareas(
            @RequestParam(required = false) String costCenterCode,
            Authentication authentication) {
        String user = authentication != null ? authentication.getName() : "salvador.cisneros";
        String roles = extractRolesCsv(authentication);
        return ResponseEntity.ok(workflowClient.getMyTasks(user, roles, costCenterCode));
    }

    @Operation(summary = "Consultar diagrama BPMN PNG de la requisición desde ms-workflow")
    @GetMapping(value = "/requisiciones/{id}/diagrama-workflow", produces = MediaType.IMAGE_PNG_VALUE)
    @PreAuthorize("hasAnyAuthority('POLIZA_EV_REQUISICION_VER_PROPIAS','POLIZA_EV_REQUISICION_VER_CC','POLIZA_EV_REQUISICION_VER_TODAS','POLIZA_BANDEJA_VER')")
    public ResponseEntity<byte[]> obtenerDiagramaWorkflow(@PathVariable Long id) {
        RequisicionDetalleResponse det = service.obtenerDetalleRequisicion(id);
        String pid = det.getRequisicion().getProcessInstanceId();
        if (pid == null || pid.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(workflowClient.getInstanceDiagram(pid));
    }

    @Operation(summary = "Consultar y forzar sincronización de eventos Transactional Outbox hacia ms-workflow")
    @PostMapping("/outbox/sincronizar")
    @PreAuthorize("hasAnyAuthority('POLIZA_CONFIG_ADMIN','WORKFLOW_INSTANCIAS_ADMIN')")
    public ResponseEntity<Map<String, Object>> sincronizarOutbox() {
        int procesados = service.procesarEventosOutboxPendientes();
        List<OutboxEvent> eventos = service.listarEventosOutbox();
        return ResponseEntity.ok(Map.of(
                "procesadosEnEjecucion", procesados,
                "eventos", eventos
        ));
    }

    private String extractRolesCsv(Authentication authentication) {
        if (authentication == null || authentication.getAuthorities() == null) {
            return "ROLE_SOLICITANTE";
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.joining(","));
    }
}
