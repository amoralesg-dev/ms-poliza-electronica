package com.rassini.poliza.service.impl;

import com.rassini.poliza.dto.CrearOrdenCompraRequest;
import com.rassini.poliza.dto.OrdenCompraResponse;
import com.rassini.poliza.entity.OrdenCompra;
import com.rassini.poliza.exception.BusinessException;
import com.rassini.poliza.exception.ResourceNotFoundException;
import com.rassini.poliza.repository.OrdenCompraRepository;
import com.rassini.poliza.repository.RequisicionEvaluacionRepository;
import com.rassini.poliza.service.OrdenCompraService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrdenCompraServiceImpl implements OrdenCompraService {

    private static final BigDecimal DEFAULT_TASA_IVA = new BigDecimal("0.1600");

    private final OrdenCompraRepository ordenCompraRepository;
    private final RequisicionEvaluacionRepository requisicionEvaluacionRepository;

    @Override
    @Transactional
    public OrdenCompraResponse crearOrdenCompra(CrearOrdenCompraRequest request, String actingUser) {
        String noOc = request.getNoOc().trim();
        Optional<OrdenCompra> existing = ordenCompraRepository.findByNoOc(noOc);
        if (existing.isPresent()) {
            log.info("Orden de compra ya existente (idempotencia por noOc): id={}, noOc={}",
                    existing.get().getId(), noOc);
            return toResponse(existing.get());
        }

        if (request.getRequisicionId() != null
                && !requisicionEvaluacionRepository.existsById(request.getRequisicionId())) {
            throw new ResourceNotFoundException(
                    "No se encontró la requisición con id " + request.getRequisicionId());
        }

        String realiza = resolveRealiza(request.getRealiza(), actingUser);
        BigDecimal subtotal = request.getSubtotal().setScale(2, RoundingMode.HALF_UP);
        BigDecimal tasaIva = (request.getTasaIva() != null ? request.getTasaIva() : DEFAULT_TASA_IVA)
                .setScale(4, RoundingMode.HALF_UP);
        BigDecimal iva = request.getIva() != null
                ? request.getIva().setScale(2, RoundingMode.HALF_UP)
                : subtotal.multiply(tasaIva).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = request.getTotal() != null
                ? request.getTotal().setScale(2, RoundingMode.HALF_UP)
                : subtotal.add(iva).setScale(2, RoundingMode.HALF_UP);

        LocalDateTime now = LocalDateTime.now();
        OrdenCompra entity = OrdenCompra.builder()
                .requisicionId(request.getRequisicionId())
                .noOc(noOc)
                .empresa(request.getEmpresa().trim())
                .proveedor(request.getProveedor().trim())
                .cotizacionNo(trimToNull(request.getCotizacionNo()))
                .fechaEntrega(request.getFechaEntrega())
                .moneda(request.getMoneda().trim().toUpperCase(Locale.ROOT))
                .autoriza(request.getAutoriza().trim())
                .realiza(realiza)
                .codigoPgSpgPtda(trimToNull(request.getCodigoPgSpgPtda()))
                .unidadPartidas(trimToNull(request.getUnidadPartidas()))
                .subtotal(subtotal)
                .tasaIva(tasaIva)
                .iva(iva)
                .total(total)
                .credito(trimToNull(request.getCredito()))
                .formaPago(trimToNull(request.getFormaPago()))
                .domicilioFacturacion(trimToNull(request.getDomicilioFacturacion()))
                .direccionEntrega(trimToNull(request.getDireccionEntrega()))
                .observaciones(trimToNull(request.getObservaciones()))
                .createdAt(now)
                .updatedAt(now)
                .build();

        try {
            OrdenCompra saved = ordenCompraRepository.save(entity);
            log.info("Orden de compra registrada: id={}, noOc={}, usuario={}", saved.getId(), saved.getNoOc(), realiza);
            return toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            return ordenCompraRepository.findByNoOc(noOc)
                    .map(concurrent -> {
                        log.info("Orden de compra recuperada tras inserción concurrente (idempotencia): id={}, noOc={}",
                                concurrent.getId(), noOc);
                        return toResponse(concurrent);
                    })
                    .orElseThrow(() -> ex);
        }
    }

    private String resolveRealiza(String requestRealiza, String actingUser) {
        String trimmed = trimToNull(requestRealiza);
        if (trimmed != null) {
            return trimmed;
        }
        String fallback = trimToNull(actingUser);
        if (fallback != null) {
            return fallback;
        }
        throw new BusinessException("El campo realiza es obligatorio");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private OrdenCompraResponse toResponse(OrdenCompra entity) {
        return OrdenCompraResponse.builder()
                .id(entity.getId())
                .requisicionId(entity.getRequisicionId())
                .noOc(entity.getNoOc())
                .empresa(entity.getEmpresa())
                .proveedor(entity.getProveedor())
                .cotizacionNo(entity.getCotizacionNo())
                .fechaEntrega(entity.getFechaEntrega())
                .moneda(entity.getMoneda())
                .autoriza(entity.getAutoriza())
                .realiza(entity.getRealiza())
                .codigoPgSpgPtda(entity.getCodigoPgSpgPtda())
                .unidadPartidas(entity.getUnidadPartidas())
                .subtotal(entity.getSubtotal())
                .tasaIva(entity.getTasaIva())
                .iva(entity.getIva())
                .total(entity.getTotal())
                .credito(entity.getCredito())
                .formaPago(entity.getFormaPago())
                .domicilioFacturacion(entity.getDomicilioFacturacion())
                .direccionEntrega(entity.getDireccionEntrega())
                .observaciones(entity.getObservaciones())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
