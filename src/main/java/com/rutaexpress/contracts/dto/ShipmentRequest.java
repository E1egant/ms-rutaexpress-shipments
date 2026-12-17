package com.rutaexpress.contracts.dto;

/**
 * Payload de creación de un envío.
 */
public record ShipmentRequest(
        String origin,
        String destination,
        Long courierId,
        String serviceType,
        RecipientDto recipient,
        PackageDto packageInfo) {
}
