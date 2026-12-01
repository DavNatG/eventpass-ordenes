package com.eventpass.ordenes.cola;

/**
 * Mensaje que el MS Órdenes publica en la cola SQS {@code eventpass-ordenes-creadas}.
 * Lo consume la función Lambda {@code eventpass-emitir-tickets}.
 *
 * <pre>
 * { "ordenId": 7, "eventoId": 1, "eventoNombre": "Festival Andes Sound", "cantidad": 2 }
 * </pre>
 */
public record OrdenCreadaMensaje(
        Long ordenId,
        Long eventoId,
        String eventoNombre,
        int cantidad
) {
}
