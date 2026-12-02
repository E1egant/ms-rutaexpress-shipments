package com.rutaexpress.contracts.event;

import com.rutaexpress.contracts.ShipmentStatus;
import java.time.Instant;
import java.util.UUID;

/** Evento de `audit.timeline`: quién, qué, cuándo y desde dónde. */
public record AuditEvent(
        UUID eventId,
        String eventType,
        Long shipmentId,
        String trackingNumber,
        ShipmentStatus status,
        ShipmentStatus previousStatus,
        String actor,
        String source,
        Instant occurredAt) {
}
