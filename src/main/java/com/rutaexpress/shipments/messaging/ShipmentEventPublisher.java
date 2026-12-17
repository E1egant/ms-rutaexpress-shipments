package com.rutaexpress.shipments.messaging;

import com.rutaexpress.contracts.MessagingConstants;
import com.rutaexpress.contracts.ShipmentStatus;
import com.rutaexpress.contracts.event.AuditEvent;
import com.rutaexpress.contracts.event.ShipmentEvent;
import com.rutaexpress.shipments.config.CurrentUser;
import com.rutaexpress.shipments.domain.Shipment;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
public class ShipmentEventPublisher {

    static final String SOURCE = "ms-rutaexpress-shipments";
    private static final Logger log = LoggerFactory.getLogger(ShipmentEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public ShipmentEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(Shipment shipment, ShipmentStatus previous) {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now();
        String type = previous == null ? "SHIPMENT_CREATED" : "SHIPMENT_STATUS_CHANGED";
        String actor = CurrentUser.name();

        ShipmentEvent event = new ShipmentEvent(eventId, type, 1, shipment.getId(), shipment.getTrackingNumber(),
                shipment.getStatus(), previous, actor, shipment.getOrigin(), shipment.getDestination(),
                shipment.getServiceType(), now);
        AuditEvent audit = new AuditEvent(eventId, type, shipment.getId(), shipment.getTrackingNumber(),
                shipment.getStatus(), previous, actor, SOURCE, now);

        afterCommit(() -> {
            send(MessagingConstants.SHIPMENT_EVENTS_TOPIC, String.valueOf(event.shipmentId()), event);
            send(MessagingConstants.AUDIT_TIMELINE_TOPIC, eventId.toString(), audit);
        });
    }

    private void send(String topic, String key, Object payload) {
        try {
            kafkaTemplate.send(topic, key, payload).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Kafka no confirmó el evento topic={} key={} payload={}", topic, key, payload, error);
                } else {
                    log.info("Evento publicado topic={} partition={} offset={} key={}", topic,
                            result.getRecordMetadata().partition(), result.getRecordMetadata().offset(), key);
                }
            });
        } catch (RuntimeException e) {
            log.error("No se pudo publicar en Kafka topic={} key={} payload={}", topic, key, payload, e);
        }
    }

    // Evita publicar eventos de una transacción que termina en rollback
    private void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }
}
