package com.rutaexpress.shipments.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rutaexpress.contracts.MessagingConstants;
import java.time.Duration;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.config.TopicConfig;
import org.springframework.boot.autoconfigure.kafka.DefaultKafkaProducerFactoryCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

@Configuration
@EnableConfigurationProperties(KafkaTopicProperties.class)
public class KafkaConfig {

    @Bean
    NewTopic shipmentEventsTopic(KafkaTopicProperties props) {
        return topic(MessagingConstants.SHIPMENT_EVENTS_TOPIC, props,
                TopicConfig.CLEANUP_POLICY_DELETE, props.eventsRetention());
    }

    @Bean
    NewTopic auditTimelineTopic(KafkaTopicProperties props) {
        return topic(MessagingConstants.AUDIT_TIMELINE_TOPIC, props, "compact,delete", props.auditRetention());
    }

    // El ObjectMapper de Boot escribe las fechas en ISO-8601
    @Bean
    @SuppressWarnings("unchecked")
    DefaultKafkaProducerFactoryCustomizer jsonValueSerializer(ObjectMapper objectMapper) {
        return factory -> ((DefaultKafkaProducerFactory<String, Object>) factory)
                .setValueSerializer(new JsonSerializer<Object>(objectMapper).noTypeInfo());
    }

    private NewTopic topic(String name, KafkaTopicProperties props, String cleanupPolicy, Duration retention) {
        return TopicBuilder.name(name)
                .partitions(props.partitions())
                .replicas(props.replicas())
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, cleanupPolicy)
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(retention.toMillis()))
                .config(TopicConfig.MIN_IN_SYNC_REPLICAS_CONFIG, String.valueOf(Math.min(2, props.replicas())))
                .build();
    }
}
