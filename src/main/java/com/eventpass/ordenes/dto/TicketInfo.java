package com.eventpass.ordenes.dto;

import java.time.LocalDateTime;

/**
 * Vista de un ticket tal como la devuelve el MS Tickets.
 */
public record TicketInfo(
        Long id,
        Long ordenId,
        String codigoQr,
        String estado,
        LocalDateTime fechaEmision
) {
}
