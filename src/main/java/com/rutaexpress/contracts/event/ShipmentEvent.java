package com.rutaexpress.contracts.event;

import com.rutaexpress.contracts.ShipmentStatus;
import java.time.Instant;
import java.util.UUID;

/** Evento de `shipments.events`; lo consumen auditoría y reportería. */
public record ShipmentEvent(
        UUID eventId,
        String eventType,
        int schemaVersion,
        Long shipmentId,
        String trackingNumber,
        ShipmentStatus status,
        ShipmentStatus previousStatus,
        String actor,
        String origin,
        String destination,
        String serviceType,
        Instant occurredAt) {
}
