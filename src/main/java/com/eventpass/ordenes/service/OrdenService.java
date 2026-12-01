package com.eventpass.ordenes.service;

import com.eventpass.common.exception.ConflictException;
import com.eventpass.common.exception.ResourceNotFoundException;
import com.eventpass.common.exception.ServicioNoDisponibleException;
import com.eventpass.ordenes.client.AuthClient;
import com.eventpass.ordenes.client.AuthClient.UsuarioInfo;
import com.eventpass.ordenes.client.EventosClient;
import com.eventpass.ordenes.client.EventosClient.EventoInfo;
import com.eventpass.ordenes.client.TicketsClient;
import com.eventpass.ordenes.cola.OrdenCreadaMensaje;
import com.eventpass.ordenes.cola.PublicadorOrdenes;
import com.eventpass.ordenes.dto.OrdenRequest;
import com.eventpass.ordenes.dto.OrdenResponse;
import com.eventpass.ordenes.dto.TicketInfo;
import com.eventpass.ordenes.model.EstadoOrden;
import com.eventpass.ordenes.model.Orden;
import com.eventpass.ordenes.repository.OrdenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Lógica de negocio de la venta de entradas (MS Órdenes).
 *
 * Flujo de compra (saga con compensación):
 * <ol>
 *   <li>Valida el usuario en el MS Autenticación (404 si no existe).</li>
 *   <li>Descuenta el aforo en el MS Eventos de forma atómica (409 si no queda).</li>
 *   <li>Guarda la orden como ACEPTADA (aceptación inmediata).</li>
 *   <li>Publica la orden en la cola SQS; la Lambda emitirá los tickets.</li>
 * </ol>
 * Si el paso 4 falla, se compensa: se devuelve el aforo y la orden queda ANULADA.
 *
 * Los métodos que llaman a otros servicios no son {@code @Transactional} a
 * propósito: no se debe tener una transacción de BD abierta mientras se
 * espera una respuesta por la red.
 */
@Service
public class OrdenService {

    private static final Logger log = LoggerFactory.getLogger(OrdenService.class);

    private final OrdenRepository ordenes;
    private final AuthClient auth;
    private final EventosClient eventos;
    private final TicketsClient tickets;
    private final PublicadorOrdenes publicador;

    public OrdenService(OrdenRepository ordenes, AuthClient auth, EventosClient eventos,
                        TicketsClient tickets, PublicadorOrdenes publicador) {
        this.ordenes = ordenes;
        this.auth = auth;
        this.eventos = eventos;
        this.tickets = tickets;
        this.publicador = publicador;
    }

    @Transactional(readOnly = true)
    public List<OrdenResponse> listar() {
        return ordenes.findAll().stream().map(OrdenResponse::desde).toList();
    }

    /** Detalle con los tickets consultados al MS Tickets (si no responde, se omiten). */
    public OrdenResponse obtener(Long id) {
        Orden orden = buscar(id);
        List<TicketInfo> emitidos;
        try {
            emitidos = tickets.listarPorOrden(id);
        } catch (ServicioNoDisponibleException e) {
            log.warn("No se pudieron leer los tickets de la orden {}: {}", id, e.getMessage());
            emitidos = List.of();
        }
        return OrdenResponse.desde(orden, emitidos);
    }

    public OrdenResponse crear(OrdenRequest request) {
        UsuarioInfo usuario = auth.obtenerUsuario(request.usuarioId());
        EventoInfo evento = eventos.descontarAforo(request.eventoId(), request.cantidad());

        BigDecimal total = evento.precio().multiply(BigDecimal.valueOf(request.cantidad()));
        Orden orden = ordenes.save(new Orden(usuario.id(), usuario.nombre(),
                evento.id(), evento.nombre(), request.cantidad(), total));

        try {
            publicador.publicar(new OrdenCreadaMensaje(
                    orden.getId(), evento.id(), evento.nombre(), orden.getCantidad()));
        } catch (RuntimeException e) {
            compensar(orden);
            throw e;
        }
        return OrdenResponse.desde(buscar(orden.getId()));
    }

    /**
     * La llama la función Lambda después de emitir los tickets.
     * Es idempotente: confirmar dos veces la misma orden no cambia nada.
     */
    @Transactional
    public OrdenResponse confirmar(Long id) {
        Orden orden = buscar(id);
        if (orden.getEstado() == EstadoOrden.ANULADA) {
            throw new ConflictException("La orden " + id + " está ANULADA y no puede confirmarse");
        }
        orden.setEstado(EstadoOrden.TICKETS_EMITIDOS);
        return OrdenResponse.desde(ordenes.save(orden));
    }

    /** Anula la orden: devuelve el aforo, anula sus tickets y la elimina. */
    public void eliminar(Long id) {
        Orden orden = buscar(id);
        // Una orden ANULADA por compensación ya devolvió su aforo: no se devuelve dos veces
        if (orden.getEstado() != EstadoOrden.ANULADA) {
            eventos.devolverAforo(orden.getEventoId(), orden.getCantidad());
            tickets.anularPorOrden(id);
        }
        ordenes.delete(orden);
    }

    private void compensar(Orden orden) {
        log.warn("Compensando la orden {}: se devuelve el aforo y queda ANULADA", orden.getId());
        try {
            eventos.devolverAforo(orden.getEventoId(), orden.getCantidad());
        } catch (RuntimeException e) {
            log.error("No se pudo devolver el aforo de la orden {}", orden.getId(), e);
        }
        orden.setEstado(EstadoOrden.ANULADA);
        ordenes.save(orden);
    }

    private Orden buscar(Long id) {
        return ordenes.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden no encontrada con id " + id));
    }

}
