package com.rutaexpress.shipments.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.rutaexpress.contracts.event.EmailPayload;
import com.rutaexpress.contracts.event.MessageEnvelope;
import com.rutaexpress.shipments.config.RabbitProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@ExtendWith(MockitoExtension.class)
class NotificationPublisherTest {

    @Mock
    RabbitTemplate rabbitTemplate;

    private NotificationPublisher publisher() {
        return new NotificationPublisher(rabbitTemplate, new RabbitProperties("cmd.direct",
                new RabbitProperties.RoutingKeys("email.send", "warehouse.ticket", "label.gen")));
    }

    @Test
    void elEmailSePublicaEnCmdDirectConEnvelope() {
        publisher().publish("email", "a@x.com", "Asunto", "Cuerpo");

        ArgumentCaptor<MessageEnvelope<?>> captor = ArgumentCaptor.forClass(MessageEnvelope.class);
        verify(rabbitTemplate).convertAndSend(eq("cmd.direct"), eq("email.send"), captor.capture());
        MessageEnvelope<?> envelope = captor.getValue();
        assertThat(envelope.type()).isEqualTo("email.send");
        assertThat(envelope.eventId()).isNotNull();
        assertThat(envelope.traceId()).isNotBlank();
        assertThat(envelope.payload()).isEqualTo(new EmailPayload("email", "a@x.com", "Asunto", "Cuerpo"));
    }

    @Test
    void ticketYEtiquetaUsanSuRoutingKey() {
        publisher().publishWarehouseTicket("RE-1", "a@x.com");
        publisher().publishLabel("RE-1", "a@x.com");

        verify(rabbitTemplate).convertAndSend(eq("cmd.direct"), eq("warehouse.ticket"), any(Object.class));
        verify(rabbitTemplate).convertAndSend(eq("cmd.direct"), eq("label.gen"), any(Object.class));
    }

    @Test
    void siElBrokerFallaNoSePropagaLaExcepcion() {
        doThrow(new AmqpConnectException(new RuntimeException("caído")))
                .when(rabbitTemplate).convertAndSend(eq("cmd.direct"), eq("email.send"), any(Object.class));

        publisher().publish("email", "a@x.com", "s", "b");
    }
}
