package com.eventpass.ordenes.model;

/**
 * Ciclo de vida de una orden de compra.
 *
 * <pre>
 * ACEPTADA ──(Lambda emite los tickets)──> TICKETS_EMITIDOS
 *     └──────────(usuario anula)──────────> ANULADA
 * </pre>
 *
 * ACEPTADA es la "aceptación inmediata" de la compra: el aforo ya está
 * descontado y la orden quedó en la cola SQS esperando la emisión de tickets.
 */
public enum EstadoOrden {
    ACEPTADA,
    TICKETS_EMITIDOS,
    ANULADA
}
