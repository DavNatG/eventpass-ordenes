package com.eventpass.common.exception;

/**
 * Se lanza cuando un microservicio del que dependemos (o la cola SQS)
 * no responde. El {@link GlobalExceptionHandler} la traduce a HTTP 503,
 * para que el cliente sepa que puede reintentar más tarde.
 */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }

}
