package com.eventpass.ordenes.cola;

import com.eventpass.ordenes.client.TicketsClient;
import com.eventpass.ordenes.model.EstadoOrden;
import com.eventpass.ordenes.repository.OrdenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

/**
 * Modo LOCAL (sin AWS): en vez de encolar, emite los tickets llamando directo
 * al MS Tickets y confirma la orden en el acto. Se activa cuando
 * {@code eventpass.sqs.queue-url} está vacía (docker compose en el PC).
 */
@Component
@ConditionalOnExpression("'${eventpass.sqs.queue-url:}'.isBlank()")
public class DirectoPublicadorOrdenes implements PublicadorOrdenes {

    private static final Logger log = LoggerFactory.getLogger(DirectoPublicadorOrdenes.class);

    private final TicketsClient tickets;
    private final OrdenRepository ordenes;

    public DirectoPublicadorOrdenes(TicketsClient tickets, OrdenRepository ordenes) {
        this.tickets = tickets;
        this.ordenes = ordenes;
    }

    @Override
    public void publicar(OrdenCreadaMensaje mensaje) {
        tickets.emitir(mensaje);
        ordenes.findById(mensaje.ordenId()).ifPresent(orden -> {
            orden.setEstado(EstadoOrden.TICKETS_EMITIDOS);
            ordenes.save(orden);
        });
        log.info("Orden {}: tickets emitidos en modo directo (sin SQS)", mensaje.ordenId());
    }

    @Override
    public String modo() {
        return "directo";
    }

}
