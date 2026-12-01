package com.eventpass.ordenes.client;

import com.eventpass.common.exception.ConflictException;
import com.eventpass.common.exception.ResourceNotFoundException;
import com.eventpass.common.exception.ServicioNoDisponibleException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.function.Supplier;

/**
 * Base de los clientes REST entre microservicios.
 *
 * Traduce las respuestas de error del servicio remoto (mismo formato
 * {@code ApiError}) a las excepciones locales, de modo que un 404 o un 409
 * del MS Eventos llega al cliente final con el mismo código y mensaje.
 * Si el servicio no responde, se lanza {@link ServicioNoDisponibleException} (503).
 */
abstract class ClienteBase {

    private final ObjectMapper json;
    private final String nombreServicio;

    protected final RestClient http;

    protected ClienteBase(RestClient http, ObjectMapper json, String nombreServicio) {
        this.http = http;
        this.json = json;
        this.nombreServicio = nombreServicio;
    }

    /** Ejecuta la llamada y traduce las fallas de red a 503. */
    protected <T> T llamar(Supplier<T> llamada) {
        try {
            return llamada.get();
        } catch (ResourceAccessException e) {
            throw new ServicioNoDisponibleException(
                    "El " + nombreServicio + " no está disponible. Intenta nuevamente.", e);
        }
    }

    /** Manejador para {@code RestClient.onStatus(HttpStatusCode::isError, ...)}. */
    protected void traducirError(Object request, ClientHttpResponse response) throws IOException {
        HttpStatusCode status = response.getStatusCode();
        String mensaje = leerMensaje(response);
        if (status.value() == HttpStatus.NOT_FOUND.value()) {
            throw new ResourceNotFoundException(mensaje);
        }
        if (status.value() == HttpStatus.CONFLICT.value()) {
            throw new ConflictException(mensaje);
        }
        throw new ServicioNoDisponibleException(
                "El " + nombreServicio + " respondió " + status.value() + ": " + mensaje, null);
    }

    private String leerMensaje(ClientHttpResponse response) {
        try {
            JsonNode cuerpo = json.readTree(response.getBody());
            if (cuerpo != null && cuerpo.hasNonNull("message")) {
                return cuerpo.get("message").asText();
            }
        } catch (IOException | RuntimeException ignorado) {
            // cuerpo vacío o no JSON: se usa el mensaje genérico
        }
        return "error en " + nombreServicio;
    }

}
