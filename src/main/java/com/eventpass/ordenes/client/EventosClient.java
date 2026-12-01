package com.eventpass.ordenes.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Cliente REST del MS Eventos (control de aforo).
 */
@Component
public class EventosClient extends ClienteBase {

    public record EventoInfo(Long id, String nombre, int aforoDisponible, BigDecimal precio) {
    }

    public EventosClient(@Qualifier("eventosRestClient") RestClient http, ObjectMapper json) {
        super(http, json, "MS Eventos");
    }

    /** POST /api/eventos/{id}/aforo/descontar -> 404 / 409 si no queda aforo */
    public EventoInfo descontarAforo(Long eventoId, int cantidad) {
        return moverAforo(eventoId, cantidad, "descontar");
    }

    /** POST /api/eventos/{id}/aforo/devolver (compensación) */
    public EventoInfo devolverAforo(Long eventoId, int cantidad) {
        return moverAforo(eventoId, cantidad, "devolver");
    }

    private EventoInfo moverAforo(Long eventoId, int cantidad, String accion) {
        return llamar(() -> http.post()
                .uri("/api/eventos/{id}/aforo/{accion}", eventoId, accion)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("cantidad", cantidad))
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::traducirError)
                .body(EventoInfo.class));
    }

}
