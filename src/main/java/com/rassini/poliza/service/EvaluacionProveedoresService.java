package com.rassini.poliza.service;

import com.rassini.poliza.dto.*;
import com.rassini.poliza.entity.CentroCosto;
import com.rassini.poliza.entity.OutboxEvent;
import com.rassini.poliza.entity.PartidaPresupuestal;
import com.rassini.poliza.entity.ProveedorPotencial;
import com.rassini.poliza.entity.RequisicionEvaluacion;

import java.util.List;

public interface EvaluacionProveedoresService {

    List<CentroCosto> listarCentrosCosto();

    List<PartidaPresupuestal> listarPartidasPresupuestales(String centroCostoClave);

    List<ProveedorPotencial> listarProveedoresPotenciales();

    List<RequisicionEvaluacion> listarRequisiciones();

    RequisicionDetalleResponse obtenerDetalleRequisicion(Long requisicionId);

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
