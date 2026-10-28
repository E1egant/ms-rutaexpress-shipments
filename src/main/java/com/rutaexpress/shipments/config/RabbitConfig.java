package com.rutaexpress.shipments.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * El exchange se declara aquí también (idempotente) para que publicar nunca falle por ausencia;
 * colas, DLQ y bindings los declara el consumidor (ms-rutaexpress-notify).
 */
@Configuration
@EnableConfigurationProperties(RabbitProperties.class)
public class RabbitConfig {

    @Bean
    DirectExchange cmdDirectExchange(RabbitProperties properties) {
        return new DirectExchange(properties.directExchange(), true, false);
    }

    @Bean
    Jackson2JsonMessageConverter messageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
