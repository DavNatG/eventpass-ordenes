package com.eventpass.ordenes;

import com.eventpass.ordenes.cola.DirectoPublicadorOrdenes;
import com.eventpass.ordenes.cola.PublicadorOrdenes;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sin SQS_QUEUE_URL el contexto arranca en modo local (publicador directo).
 */
@SpringBootTest
class OrdenesApplicationTest {

    @Autowired
    private PublicadorOrdenes publicador;

    @Test
    void sinColaConfiguradaUsaElModoDirecto() {
        assertThat(publicador).isInstanceOf(DirectoPublicadorOrdenes.class);
        assertThat(publicador.modo()).isEqualTo("directo");
    }

}
