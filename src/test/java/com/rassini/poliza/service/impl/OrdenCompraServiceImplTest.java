package com.rassini.poliza.service.impl;

import com.rassini.poliza.dto.CrearOrdenCompraRequest;
import com.rassini.poliza.dto.OrdenCompraResponse;
import com.rassini.poliza.entity.OrdenCompra;
import com.rassini.poliza.exception.ResourceNotFoundException;
import com.rassini.poliza.repository.OrdenCompraRepository;
import com.rassini.poliza.repository.RequisicionEvaluacionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrdenCompraServiceImplTest {

    @Mock
    private OrdenCompraRepository ordenCompraRepository;

    @Mock
    private RequisicionEvaluacionRepository requisicionEvaluacionRepository;

    private OrdenCompraServiceImpl service;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        service = new OrdenCompraServiceImpl(ordenCompraRepository, requisicionEvaluacionRepository);
    }

    @Test
    void crearOrdenCompra_savesSuccessfullyAndCalculatesDefaultIvaAndTotal() {
        CrearOrdenCompraRequest request = CrearOrdenCompraRequest.builder()
                .requisicionId(10L)
                .noOc("  OC-2026-000142  ")
                .empresa("Rassini Suspensiones S.A. de C.V.")
                .proveedor("Solcomp Telecomunicaciones S.A. de C.V.")
                .cotizacionNo("COT-SOL-2026-0409")
                .fechaEntrega(LocalDate.of(2027, 1, 15))
                .moneda("mxn")
                .autoriza("Carlos Mendoza")
                .subtotal(new BigDecimal("1000.00"))
                .credito("30 días")
                .formaPago("SPEI")
                .build();

        when(ordenCompraRepository.findByNoOc("OC-2026-000142")).thenReturn(Optional.empty());
        when(requisicionEvaluacionRepository.existsById(10L)).thenReturn(true);
        when(ordenCompraRepository.save(any(OrdenCompra.class))).thenAnswer(inv -> {
            OrdenCompra entity = inv.getArgument(0);
            entity.setId(99L);
            return entity;
        });

        OrdenCompraResponse response = service.crearOrdenCompra(request, "roberto.gallardo");

        assertEquals(99L, response.getId());
        assertEquals("OC-2026-000142", response.getNoOc());
        assertEquals("MXN", response.getMoneda());
        assertEquals("roberto.gallardo", response.getRealiza());
        assertEquals(new BigDecimal("1000.00"), response.getSubtotal());
        assertEquals(new BigDecimal("0.1600"), response.getTasaIva());
        assertEquals(new BigDecimal("160.00"), response.getIva());
        assertEquals(new BigDecimal("1160.00"), response.getTotal());
        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());

        ArgumentCaptor<OrdenCompra> captor = ArgumentCaptor.forClass(OrdenCompra.class);
        verify(ordenCompraRepository).save(captor.capture());
        assertEquals("OC-2026-000142", captor.getValue().getNoOc());
    }

    @Test
    void crearOrdenCompra_existingNoOcReturnsExistingRecordIdempotently() {
        OrdenCompra existing = OrdenCompra.builder()
                .id(42L)
                .noOc("OC-2026-000142")
                .empresa("Rassini")
                .proveedor("Solcomp")
                .fechaEntrega(LocalDate.of(2027, 1, 15))
                .moneda("MXN")
                .autoriza("Carlos")
                .realiza("Roberto")
                .subtotal(new BigDecimal("500.00"))
                .tasaIva(new BigDecimal("0.1600"))
                .iva(new BigDecimal("80.00"))
                .total(new BigDecimal("580.00"))
                .build();

        CrearOrdenCompraRequest request = CrearOrdenCompraRequest.builder()
                .noOc("  OC-2026-000142  ")
                .empresa("Rassini")
                .proveedor("Solcomp")
                .fechaEntrega(LocalDate.of(2027, 1, 15))
                .moneda("MXN")
                .autoriza("Carlos")
                .realiza("Roberto")
                .subtotal(new BigDecimal("500.00"))
                .build();

        when(ordenCompraRepository.findByNoOc("OC-2026-000142")).thenReturn(Optional.of(existing));

        OrdenCompraResponse response = service.crearOrdenCompra(request, "roberto.gallardo");

        assertEquals(42L, response.getId());
        assertEquals("OC-2026-000142", response.getNoOc());
        verify(ordenCompraRepository, never()).save(any());
    }

    @Test
    void crearOrdenCompra_concurrentInsertCollisionReturnsExistingRecordIdempotently() {
        OrdenCompra concurrentExisting = OrdenCompra.builder()
                .id(77L)
                .noOc("OC-2026-000199")
                .empresa("Rassini")
                .proveedor("Solcomp")
                .fechaEntrega(LocalDate.of(2027, 1, 15))
                .moneda("MXN")
                .autoriza("Carlos")
                .realiza("Roberto")
                .subtotal(new BigDecimal("500.00"))
                .tasaIva(new BigDecimal("0.1600"))
                .iva(new BigDecimal("80.00"))
                .total(new BigDecimal("580.00"))
                .build();

        CrearOrdenCompraRequest request = CrearOrdenCompraRequest.builder()
                .noOc("OC-2026-000199")
                .empresa("Rassini")
                .proveedor("Solcomp")
                .fechaEntrega(LocalDate.of(2027, 1, 15))
                .moneda("MXN")
                .autoriza("Carlos")
                .realiza("Roberto")
                .subtotal(new BigDecimal("500.00"))
                .build();

        when(ordenCompraRepository.findByNoOc("OC-2026-000199"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(concurrentExisting));
        when(ordenCompraRepository.save(any(OrdenCompra.class)))
                .thenThrow(new DataIntegrityViolationException("Duplicate entry"));

        OrdenCompraResponse response = service.crearOrdenCompra(request, "roberto.gallardo");

        assertEquals(77L, response.getId());
        assertEquals("OC-2026-000199", response.getNoOc());
    }

    @Test
    void crearOrdenCompra_nonExistentRequisicionThrowsResourceNotFoundException() {
        CrearOrdenCompraRequest request = CrearOrdenCompraRequest.builder()
                .requisicionId(999L)
                .noOc("OC-2026-000143")
                .empresa("Rassini")
                .proveedor("Solcomp")
                .fechaEntrega(LocalDate.of(2027, 1, 15))
                .moneda("USD")
                .autoriza("Carlos")
                .realiza("Roberto")
                .subtotal(new BigDecimal("500.00"))
                .build();

        when(ordenCompraRepository.findByNoOc("OC-2026-000143")).thenReturn(Optional.empty());
        when(requisicionEvaluacionRepository.existsById(999L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> service.crearOrdenCompra(request, "roberto.gallardo"));
        verify(ordenCompraRepository, never()).save(any());
    }
}
