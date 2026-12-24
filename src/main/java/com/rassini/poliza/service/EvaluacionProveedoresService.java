package com.rassini.poliza.service;

import com.rassini.poliza.dto.*;
import com.rassini.poliza.entity.CentroCosto;
import com.rassini.poliza.entity.ExpedienteDocumento;
import com.rassini.poliza.entity.OutboxEvent;
import com.rassini.poliza.entity.PartidaPresupuestal;
import com.rassini.poliza.entity.ProveedorPotencial;
import com.rassini.poliza.entity.RequisicionEvaluacion;

import java.util.List;

public interface EvaluacionProveedoresService {

    List<CentroCosto> listarCentrosCosto();

    List<PartidaPresupuestal> listarPartidasPresupuestales(String centroCostoClave);

    List<ProveedorPotencial> listarProveedoresPotenciales();

    ProveedorPotencial registrarProveedorPotencial(CrearProveedorPotencialRequest request);

    List<RequisicionEvaluacion> listarRequisiciones();

    List<RequisicionEvaluacion> listarRequisiciones(String estatus, String centroCostoClave, String empresaCodigo);

    RequisicionDetalleResponse obtenerDetalleRequisicion(Long requisicionId);

    List<ExpedienteDocumento> listarDocumentosExpediente(Long requisicionId);

    ExpedienteDocumento registrarDocumentoExpediente(Long requisicionId, RegistrarExpedienteDocumentoRequest request, String username);

    List<JustificacionAutorizadaDTO> listarJustificacionesAutorizadas(String estado);

    JustificacionAutorizadaDTO obtenerJustificacionAutorizada(Long requisicionId);

    RequisicionDetalleResponse crearRequisicionEIniciarFlujo(CrearRequisicionRequest request, String username);

    ExtraccionDocumentoIADTO extraerDatosPdf(byte[] pdfBytes, String fileName, String tipoDocumento);

    RequisicionDetalleResponse agregarCotizacion(Long requisicionId, RegistrarCotizacionRequest request, String username);

    RequisicionDetalleResponse registrarJustificacionExcepcion(Long requisicionId, String justificacionExcepcion, String username);

    RequisicionDetalleResponse completarDatosTecnicosYGenerarMatriz(Long requisicionId, List<CompletarDatosTecnicosRequest> evaluaciones, String username);

    RequisicionDetalleResponse seleccionarPartidaPresupuestal(Long requisicionId, SeleccionarPartidaPptoRequest request, String username);

    RequisicionDetalleResponse ejecutarAutorizacion(Long requisicionId, EjecutarAutorizacionRequest request, String username, String roles);

    byte[] descargarFormatoJustificacionPdf(Long requisicionId);

    int procesarEventosOutboxPendientes();

    List<OutboxEvent> listarEventosOutbox();
}
