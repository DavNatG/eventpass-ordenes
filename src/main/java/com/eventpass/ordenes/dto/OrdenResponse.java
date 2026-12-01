package com.eventpass.ordenes.dto;

import com.eventpass.ordenes.model.EstadoOrden;
import com.eventpass.ordenes.model.Orden;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Cuerpo de salida de los endpoints de órdenes.
 * {@code tickets} solo se completa en el detalle (GET /api/ordenes/{id}).
 */
public record OrdenResponse(
        Long id,
        Long usuarioId,
        String usuarioNombre,
        Long eventoId,
        String eventoNombre,
        int cantidad,
        BigDecimal total,
        EstadoOrden estado,
        LocalDateTime fecha,
        List<TicketInfo> tickets
) {

    public static OrdenResponse desde(Orden orden) {
        return desde(orden, List.of());
    }

    public static OrdenResponse desde(Orden orden, List<TicketInfo> tickets) {
        return new OrdenResponse(
                orden.getId(),
                orden.getUsuarioId(),
                orden.getUsuarioNombre(),
                orden.getEventoId(),
                orden.getEventoNombre(),
                orden.getCantidad(),
                orden.getTotal(),
                orden.getEstado(),
                orden.getFecha(),
                tickets
        );
    }

}
