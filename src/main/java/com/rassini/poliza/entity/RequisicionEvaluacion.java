package com.rassini.poliza.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "requisicion_evaluacion")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RequisicionEvaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "folio", nullable = false, unique = true, length = 40)
    private String folio;

    @Column(name = "solicitante_username", nullable = false, length = 120)
    private String solicitanteUsername;

    @Column(name = "centro_costo_clave", nullable = false, length = 30)
    private String centroCostoClave;

    @Column(name = "empresa_codigo", length = 30)
    private String empresaCodigo;

    @Column(name = "empresa_nombre", length = 150)
    private String empresaNombre;

    @Column(name = "registro_cc_creado", nullable = false)
    private Boolean registroCcCreado;

    @Column(name = "titulo_necesidad", nullable = false, length = 200)
    private String tituloNecesidad;

    @Column(name = "descripcion_necesidad", nullable = false, columnDefinition = "TEXT")
    private String descripcionNecesidad;

    @Column(name = "alcance_tecnico", columnDefinition = "TEXT")
    private String alcanceTecnico;

    @Column(name = "moneda", nullable = false, length = 10)
    private String moneda;

    @Column(name = "monto_estimado", precision = 18, scale = 2)
    private BigDecimal montoEstimado;

    @Column(name = "existe_contrato", nullable = false)
    private Boolean existeContrato;

    @Column(name = "contrato_numero", length = 80)
    private String contratoNumero;

    @Column(name = "contrato_proveedor_nombre", length = 200)
    private String contratoProveedorNombre;

    @Column(name = "contrato_rfc", length = 20)
    private String contratoRfc;

    @Column(name = "contrato_archivo_nombre", length = 255)
    private String contratoArchivoNombre;

    @Column(name = "contrato_precio", precision = 18, scale = 2)
    private BigDecimal contratoPrecio;

    @Column(name = "contrato_monto_iva", precision = 18, scale = 2)
    private BigDecimal contratoMontoIva;

    @Column(name = "contrato_dias_credito")
    private Integer contratoDiasCredito;

    @Column(name = "contrato_condiciones_comerciales", length = 500)
    private String contratoCondicionesComerciales;

    @Column(name = "contrato_fuente_extraccion", length = 50)
    private String contratoFuenteExtraccion;

    @Column(name = "existen_tres_cotizaciones", nullable = false)
    private Boolean existenTresCotizaciones;

    @Column(name = "justificacion_excepcion", columnDefinition = "TEXT")
    private String justificacionExcepcion;

    @Column(name = "cotizacion_seleccionada_id")
    private Long cotizacionSeleccionadaId;

    @Column(name = "proveedor_seleccionado_nombre", length = 200)
    private String proveedorSeleccionadoNombre;

    @Column(name = "proveedor_seleccionado_code", length = 60)
    private String proveedorSeleccionadoCode;

    @Column(name = "proveedor_seleccionado_erp_id", length = 60)
    private String proveedorSeleccionadoErpId;

    @Column(name = "condiciones_comerciales", length = 500)
    private String condicionesComerciales;

    @Column(name = "justificacion_estado", length = 30)
    private String justificacionEstado;

    @Column(name = "justificacion_documento_id")
    private Long justificacionDocumentoId;

    @Column(name = "workflow_business_key", length = 80)
    private String workflowBusinessKey;

    @Column(name = "monto_evaluado", precision = 18, scale = 2)
    private BigDecimal montoEvaluado;

    @Column(name = "partida_presupuestal_id")
    private Long partidaPresupuestalId;

    @Column(name = "partida_presupuestal_clave", length = 50)
    private String partidaPresupuestalClave;

    @Column(name = "excede_o_no_existe_ppto", nullable = false)
    private Boolean excedeONoExistePpto;

    @Column(name = "justificacion_seleccion", columnDefinition = "TEXT")
    private String justificacionSeleccion;

    @Column(name = "formato_justificacion_generado", nullable = false)
    private Boolean formatoJustificacionGenerado;

    @Column(name = "etapa_actual", nullable = false, length = 100)
    private String etapaActual;

    @Column(name = "estatus_global", nullable = false, length = 50)
    private String estatusGlobal;

    @Column(name = "process_instance_id", length = 100)
    private String processInstanceId;

    @Column(name = "workflow_sync_status", nullable = false, length = 40)
    private String workflowSyncStatus;

    @Column(name = "workflow_idempotency_key", length = 120)
    private String workflowIdempotencyKey;

    @Version
    @Column(name = "version_lock", nullable = false)
    private Long versionLock;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
