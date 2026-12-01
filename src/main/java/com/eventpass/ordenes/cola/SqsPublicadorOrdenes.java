package com.eventpass.ordenes.cola;

import com.eventpass.common.exception.ServicioNoDisponibleException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;
import software.amazon.awssdk.services.sqs.model.SendMessageResponse;

import java.util.Map;

/**
 * PRODUCTOR de la cola Amazon SQS.
 *
 * Publica cada orden aceptada en {@code eventpass-ordenes-creadas}. La función
 * Lambda {@code eventpass-emitir-tickets} (CONSUMIDOR) la toma, emite los
 * tickets en el MS Tickets y confirma la orden.
 *
 * Así una venta masiva no bloquea al comprador esperando la emisión: la cola
 * absorbe el peak y la Lambda escala sola según la cantidad de mensajes.
 */
@Component
@ConditionalOnExpression("!'${eventpass.sqs.queue-url:}'.isBlank()")
public class SqsPublicadorOrdenes implements PublicadorOrdenes {

    private static final Logger log = LoggerFactory.getLogger(SqsPublicadorOrdenes.class);

    private final SqsClient sqs;
    private final ObjectMapper json;
    private final String queueUrl;

    public SqsPublicadorOrdenes(SqsClient sqs, ObjectMapper json,
                                @Value("${eventpass.sqs.queue-url}") String queueUrl) {
        this.sqs = sqs;
        this.json = json;
        this.queueUrl = queueUrl;
    }

    @Override
    public void publicar(OrdenCreadaMensaje mensaje) {
        try {
            SendMessageResponse respuesta = sqs.sendMessage(SendMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .messageBody(json.writeValueAsString(mensaje))
                    .messageAttributes(Map.of("tipo", MessageAttributeValue.builder()
                            .dataType("String").stringValue("OrdenCreada").build()))
                    .build());
            log.info("Orden {} publicada en SQS (messageId={})", mensaje.ordenId(), respuesta.messageId());
        } catch (JsonProcessingException | SdkException e) {
            throw new ServicioNoDisponibleException(
                    "No se pudo encolar la orden para emitir los tickets. Intenta nuevamente.", e);
        }
    }

    @Override
    public String modo() {
        return "sqs";
    }

}
