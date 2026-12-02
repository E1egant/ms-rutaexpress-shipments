package com.rutaexpress.shipments.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rutaexpress.kafka")
public record KafkaTopicProperties(int partitions, short replicas, Duration eventsRetention, Duration auditRetention) {
}
