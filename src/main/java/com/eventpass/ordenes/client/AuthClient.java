package com.eventpass.ordenes.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente REST del MS Autenticación.
 */
@Component
public class AuthClient extends ClienteBase {

    public record UsuarioInfo(Long id, String nombre, String email, String rol) {
    }

    public AuthClient(@Qualifier("authRestClient") RestClient http, ObjectMapper json) {
        super(http, json, "MS Autenticación");
    }

    /** GET /api/usuarios/{id} -> 404 si no existe */
    public UsuarioInfo obtenerUsuario(Long id) {
        return llamar(() -> http.get()
                .uri("/api/usuarios/{id}", id)
                .retrieve()
                .onStatus(HttpStatusCode::isError, this::traducirError)
                .body(UsuarioInfo.class));
    }

}
