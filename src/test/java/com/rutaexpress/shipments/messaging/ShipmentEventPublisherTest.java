package com.rutaexpress.shipments.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.rutaexpress.contracts.ShipmentStatus;
import com.rutaexpress.shipments.domain.Shipment;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

@SpringBootTest(properties = {"spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "rutaexpress.kafka.replicas=1"})
@EmbeddedKafka(partitions = 3)
class ShipmentEventPublisherTest {

    @Autowired
    ShipmentEventPublisher publisher;

    @Autowired
    EmbeddedKafkaBroker broker;

    @Test
    void publicaEnAmbosTopicosConJsonTipado() {
        Shipment shipment = new Shipment();
        shipment.setId(7L);
        shipment.setTrackingNumber("RE-1");
        shipment.setOrigin("A");
        shipment.setDestination("B");
        shipment.setServiceType("Express");
        shipment.setStatus(ShipmentStatus.ASSIGNED);

        publisher.publish(shipment, ShipmentStatus.CREATED);

        Map<String, Object> props = new HashMap<>(KafkaTestUtils.consumerProps("test", "false", broker));
        props.put("auto.offset.reset", "earliest");
        try (var consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
                new StringDeserializer()).createConsumer()) {
            consumer.subscribe(List.of("shipments.events", "audit.timeline"));
            var records = KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(20), 2);

            ConsumerRecord<String, String> event = records.records("shipments.events").iterator().next();
            assertThat(event.key()).isEqualTo("7");
            assertThat(event.value()).contains("\"previousStatus\":\"CREATED\"", "\"actor\":\"anonymous\"",
                    "\"serviceType\":\"Express\"", "\"occurredAt\":\"20");
            assertThat(records.records("audit.timeline").iterator().next().value())
                    .contains("\"source\":\"ms-rutaexpress-shipments\"");
        }
    }
}
