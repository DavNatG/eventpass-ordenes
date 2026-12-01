package com.eventpass.ordenes;

import com.eventpass.common.exception.ConflictException;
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
import com.eventpass.ordenes.model.EstadoOrden;
import com.eventpass.ordenes.model.Orden;
import com.eventpass.ordenes.repository.OrdenRepository;
import com.eventpass.ordenes.service.OrdenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de la saga de compra del MS Órdenes.
 * Los demás microservicios y la cola se reemplazan por mocks de Mockito.
 */
class OrdenServiceTest {

    private OrdenRepository repo;
    private AuthClient auth;
    private EventosClient eventos;
    private TicketsClient tickets;
    private PublicadorOrdenes publicador;
    private OrdenService servicio;

    @BeforeEach
    void preparar() {
        repo = mock(OrdenRepository.class);
        auth = mock(AuthClient.class);
        eventos = mock(EventosClient.class);
        tickets = mock(TicketsClient.class);
        publicador = mock(PublicadorOrdenes.class);
        servicio = new OrdenService(repo, auth, eventos, tickets, publicador);

        when(auth.obtenerUsuario(2L)).thenReturn(new UsuarioInfo(2L, "Ben Hidalgo", "ben@eventpass.cl", "COMPRADOR"));
        when(repo.save(any(Orden.class))).thenAnswer(inv -> inv.getArgument(0));
        when(repo.findById(any())).thenAnswer(inv -> Optional.empty());
    }

    @Test
    void compraExitosaDescuentaAforoYPublicaEnLaCola() {
        when(eventos.descontarAforo(1L, 2))
                .thenReturn(new EventoInfo(1L, "Festival Andes Sound", 498, new BigDecimal("25000")));
        when(repo.findById(any())).thenAnswer(inv -> Optional.of(
                new Orden(2L, "Ben Hidalgo", 1L, "Festival Andes Sound", 2, new BigDecimal("50000"))));

        OrdenResponse orden = servicio.crear(new OrdenRequest(2L, 1L, 2));

        assertThat(orden.total()).isEqualByComparingTo("50000");
        assertThat(orden.estado()).isEqualTo(EstadoOrden.ACEPTADA);
        ArgumentCaptor<OrdenCreadaMensaje> mensaje = ArgumentCaptor.forClass(OrdenCreadaMensaje.class);
        verify(publicador).publicar(mensaje.capture());
        assertThat(mensaje.getValue().cantidad()).isEqualTo(2);
        assertThat(mensaje.getValue().eventoNombre()).isEqualTo("Festival Andes Sound");
    }

    @Test
    void sinAforoNoSeGuardaNiSePublica() {
        when(eventos.descontarAforo(1L, 600)).thenThrow(new ConflictException("Aforo insuficiente"));

        assertThatThrownBy(() -> servicio.crear(new OrdenRequest(2L, 1L, 600)))
                .isInstanceOf(ConflictException.class);
        verify(repo, never()).save(any());
        verify(publicador, never()).publicar(any());
    }

    @Test
    void siLaColaFallaSeCompensaElAforo() {
        when(eventos.descontarAforo(1L, 3))
                .thenReturn(new EventoInfo(1L, "Festival Andes Sound", 497, new BigDecimal("25000")));
        doThrow(new ServicioNoDisponibleException("SQS caída", null)).when(publicador).publicar(any());

        assertThatThrownBy(() -> servicio.crear(new OrdenRequest(2L, 1L, 3)))
                .isInstanceOf(ServicioNoDisponibleException.class);

        verify(eventos).devolverAforo(1L, 3);
        ArgumentCaptor<Orden> guardada = ArgumentCaptor.forClass(Orden.class);
        verify(repo, org.mockito.Mockito.times(2)).save(guardada.capture());
        assertThat(guardada.getValue().getEstado()).isEqualTo(EstadoOrden.ANULADA);
    }

}
