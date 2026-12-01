package com.eventpass.ordenes.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/**
 * Un {@link RestClient} por microservicio, con timeouts cortos para que una
 * dependencia caída no deje colgadas las peticiones del MS Órdenes.
 *
 * En Docker / Swarm las URL usan el nombre del servicio en la red overlay
 * (http://auth:8080), y el DNS interno de Swarm reparte entre las réplicas.
 */
@Configuration
public class ClientesConfig {

    @Bean
    RestClient authRestClient(RestClient.Builder builder,
                              @Value("${eventpass.servicios.auth-url}") String url) {
        return crear(builder, url);
    }

    @Bean
    RestClient eventosRestClient(RestClient.Builder builder,
                                 @Value("${eventpass.servicios.eventos-url}") String url) {
        return crear(builder, url);
    }

    @Bean
    RestClient ticketsRestClient(RestClient.Builder builder,
                                 @Value("${eventpass.servicios.tickets-url}") String url) {
        return crear(builder, url);
    }

    private RestClient crear(RestClient.Builder builder, String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(2));
        factory.setReadTimeout(Duration.ofSeconds(5));
        return builder.clone().baseUrl(baseUrl).requestFactory(factory).build();
    }

}
