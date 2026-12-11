package com.nmb.bancassurance.customers.events.dtos;

public record PolicyClaimEventEnvelope(
        String eventSource,
        String correlationId,
        String eventType,
        PolicyClaimEventPayload payload) { }
