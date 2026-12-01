package com.eventpass.ordenes.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

/**
 * Cliente de Amazon SQS. Las credenciales NO van en el código ni en la imagen:
 * el SDK las obtiene de la cadena por defecto (en EC2, del rol de instancia
 * LabInstanceProfile vía IMDSv2).
 */
@Configuration
@ConditionalOnExpression("!'${eventpass.sqs.queue-url:}'.isBlank()")
public class SqsConfig {

    @Bean(destroyMethod = "close")
    SqsClient sqsClient(@Value("${eventpass.sqs.region}") String region) {
        return SqsClient.builder().region(Region.of(region)).build();
    }

}
