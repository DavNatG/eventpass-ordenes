package com.eventpass.common.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Raíz del microservicio: índice de sus endpoints (GET /).
 * Sirve para comprobar rápido en el navegador qué contenedor responde.
 */
@RestController
public class ApiController {

    private record Ruta(String metodo, String path, String descripcion) {
    }

    private static final List<Ruta> RUTAS = List.of(
            new Ruta("GET", "/api/ordenes", "Lista órdenes"),
            new Ruta("GET", "/api/ordenes/{id}", "Detalle de orden con sus tickets"),
            new Ruta("POST", "/api/ordenes", "Acepta la compra y publica la orden en la cola SQS"),
            new Ruta("POST", "/api/ordenes/{id}/confirmar", "Marca la orden con tickets emitidos (lo llama la función Lambda)"),
            new Ruta("DELETE", "/api/ordenes/{id}", "Anula la orden, devuelve aforo y anula tickets")
    );

    /** GET / */
    @GetMapping("/")
    public Map<String, Object> indice() {
        return Map.of("servicio", "EventPass - MS Órdenes", "version", "1.0.0", "endpoints", RUTAS);
    }

}
