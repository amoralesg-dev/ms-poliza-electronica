package com.rassini.poliza.contrato.dto;

public enum EstadoValidacionContrato {
    PENDING_EXTRACTION,
    EXTRACTED_WITH_GAPS,
    DISCREPANCY_DETECTED,
    VALIDATED_BY_REVIEWER,
    REJECTED
}
