package com.eventpass.common.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Agrega la cabecera {@code X-Servido-Por} con el hostname del contenedor
 * (en Docker es el id del contenedor). Permite ver en Postman o con curl
 * qué réplica de Swarm atendió cada petición al escalar el servicio.
 */
@Component
public class ServidoPorFilter extends OncePerRequestFilter {

    private static final String HOSTNAME = resolverHostname();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        response.setHeader("X-Servido-Por", HOSTNAME);
        chain.doFilter(request, response);
    }

    private static String resolverHostname() {
        String desdeEntorno = System.getenv("HOSTNAME");
        if (desdeEntorno != null && !desdeEntorno.isBlank()) {
            return desdeEntorno;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "desconocido";
        }
    }

}
