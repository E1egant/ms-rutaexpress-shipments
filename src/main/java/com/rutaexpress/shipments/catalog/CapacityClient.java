package com.rutaexpress.shipments.catalog;

import com.rutaexpress.shipments.domain.Shipment;
import com.rutaexpress.shipments.exception.CapacityException;
import java.util.Arrays;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Reserva capacidad de flota en catalog al aceptar un envío. Sin `rutaexpress.catalog.url` no hace nada. */
@Component
public class CapacityClient {

    private static final Logger log = LoggerFactory.getLogger(CapacityClient.class);

    private final String baseUrl;
    private final RestClient client;

    public CapacityClient(@Value("${rutaexpress.catalog.url:}") String baseUrl, RestClient.Builder builder) {
        this.baseUrl = baseUrl;
        this.client = builder.build();
    }

    public void reserve(Shipment shipment) {
        if (baseUrl.isBlank()) {
            return;
        }
        // catalog exige valores positivos y el formulario permite 0
        double weight = Math.max(0.001, shipment.getPackageInfo().getWeightKg());
        double volume = Math.max(0.001, shipment.getPackageInfo().getVolumeM3());
        try {
            Vehicle[] fleet = client.get().uri(baseUrl + "/api/catalog/fleet")
                    .headers(this::relayToken).retrieve().body(Vehicle[].class);
            Vehicle vehicle = Arrays.stream(fleet == null ? new Vehicle[0] : fleet)
                    .filter(v -> "AVAILABLE".equals(v.status())
                            && v.availableWeightKg() >= weight && v.availableVolumeM3() >= volume)
                    .findFirst()
                    .orElseThrow(() -> new CapacityException(HttpStatus.CONFLICT, "No hay capacidad de flota disponible"));
            client.post().uri(baseUrl + "/api/catalog/fleet/{id}/reserve", vehicle.id())
                    .headers(this::relayToken)
                    .body(Map.of("weightKg", weight, "volumeM3", volume))
                    .retrieve().toBodilessEntity();
            shipment.setCourierId(vehicle.id());
        } catch (RestClientResponseException e) {
            log.warn("Catalog rechazó la reserva del envío {}: {}", shipment.getId(), e.getStatusCode());
            HttpStatus status = e.getStatusCode().value() == 409 ? HttpStatus.CONFLICT : HttpStatus.BAD_GATEWAY;
            throw new CapacityException(status, "No se pudo reservar capacidad en el catálogo");
        } catch (RestClientException e) {
            log.error("Catalog no disponible al reservar el envío {}", shipment.getId(), e);
            throw new CapacityException(HttpStatus.BAD_GATEWAY, "El catálogo no está disponible");
        }
    }

    private void relayToken(HttpHeaders headers) {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt) {
            headers.setBearerAuth(jwt.getToken().getTokenValue());
        }
    }

    record Vehicle(Long id, double availableWeightKg, double availableVolumeM3, String status) {
    }
}
