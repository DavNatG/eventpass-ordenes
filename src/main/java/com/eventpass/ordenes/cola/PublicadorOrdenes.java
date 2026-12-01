package com.eventpass.ordenes.cola;

/**
 * Puerto de salida para avisar que hay una orden nueva cuyos tickets
 * deben emitirse. Tiene dos implementaciones:
 *
 * <ul>
 *   <li>{@link SqsPublicadorOrdenes}: publica en Amazon SQS (nube). Se activa
 *       cuando existe la propiedad {@code eventpass.sqs.queue-url}.</li>
 *   <li>{@link DirectoPublicadorOrdenes}: emite los tickets llamando directo al
 *       MS Tickets (desarrollo local, sin AWS).</li>
 * </ul>
 */
public interface PublicadorOrdenes {

    void publicar(OrdenCreadaMensaje mensaje);

    /** Nombre del modo, para el log y para el índice de la API. */
    String modo();

}
