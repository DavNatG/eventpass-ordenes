package com.eventpass.ordenes.client;

import com.eventpass.ordenes.cola.OrdenCreadaMensaje;
import com.eventpass.ordenes.dto.TicketInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Cliente REST del MS Tickets.
 */
@Component
public class TicketsClient extends ClienteBase {

    private static final ParameterizedTypeReference<List<TicketInfo>> LISTA = new ParameterizedTypeReference<>() {
    };

    public TicketsClient(@Qualifier("ticketsRestClient") RestClient http, ObjectMapper json) {
        super(http, json, "MS Tickets");
    }

    /** GET /api/tickets?ordenId= */
    public List<TicketInfo> listarPorOrden(Long ordenId) {
        return llamar(() -> http.get()
                .uri(uri -> uri.path("/api/tickets").queryParam("ordenId", ordenId).build())
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::traducirError)
                .body(LISTA));
    }

    /** POST /api/tickets/emitir (modo local sin SQS; en la nube lo llama la Lambda) */
    public List<TicketInfo> emitir(OrdenCreadaMensaje mensaje) {
        return llamar(() -> http.post()
                .uri("/api/tickets/emitir")
                .contentType(MediaType.APPLICATION_JSON)
                .body(mensaje)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::traducirError)
                .body(LISTA));
    }

    /** POST /api/tickets/anular/orden/{ordenId} */
    public void anularPorOrden(Long ordenId) {
        llamar(() -> http.post()
                .uri("/api/tickets/anular/orden/{ordenId}", ordenId)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::traducirError)
                .toBodilessEntity());
    }

}
