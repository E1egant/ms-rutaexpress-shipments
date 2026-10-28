package com.rutaexpress.shipments.messaging;

import com.rutaexpress.contracts.event.EmailPayload;
import com.rutaexpress.contracts.event.MessageEnvelope;
import com.rutaexpress.contracts.event.ShipmentDocPayload;
import com.rutaexpress.shipments.config.RabbitProperties;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica comandos asíncronos (email, ticket de bodega, etiqueta) en cmd.direct, con envelope común.
 * Un fallo del broker se registra y no afecta la operación de negocio.
 */
@Component
public class NotificationPublisher {

    private static final Logger log = LoggerFactory.getLogger(NotificationPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final RabbitProperties properties;

    public NotificationPublisher(RabbitTemplate rabbitTemplate, RabbitProperties properties) {
        this.rabbitTemplate = rabbitTemplate;
        this.properties = properties;
    }

    public void publish(String channel, String recipient, String subject, String body) {
        send(properties.routing().emailSend(), recipient, recipient,
                new EmailPayload(channel, recipient, subject, body));
    }

    public void publishWarehouseTicket(String trackingNumber, String recipient) {
        send(properties.routing().warehouseTicket(), trackingNumber, recipient,
                new ShipmentDocPayload(trackingNumber, recipient));
    }

    public void publishLabel(String trackingNumber, String recipient) {
        send(properties.routing().labelGen(), trackingNumber, recipient,
                new ShipmentDocPayload(trackingNumber, recipient));
    }

    private void send(String routingKey, String correlationId, String recipient, Object payload) {
        MessageEnvelope<Object> envelope = new MessageEnvelope<>(routingKey, UUID.randomUUID(),
                Instant.now(), UUID.randomUUID().toString(), correlationId, payload);
        try {
            rabbitTemplate.convertAndSend(properties.directExchange(), routingKey, envelope);
        } catch (AmqpException e) {
            log.error("No se pudo publicar {} para {}", routingKey, recipient, e);
        }
    }
}
