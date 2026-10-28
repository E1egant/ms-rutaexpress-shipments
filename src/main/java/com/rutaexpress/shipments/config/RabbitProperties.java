package com.rutaexpress.shipments.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Exchange y routing keys de publicación, tomados de rutaexpress.rabbit.* en application.yml.
 */
@ConfigurationProperties(prefix = "rutaexpress.rabbit")
public record RabbitProperties(String directExchange, RoutingKeys routing) {

    public record RoutingKeys(String emailSend, String warehouseTicket, String labelGen) {
    }
}
