package br.com.burgerexpress.pedido.service.estado;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import java.util.List;
import org.junit.jupiter.api.Test;

class PedidoStateResolverTest {

    @Test
    void resolveOEstadoCorrespondenteACadaStatus() {
        PedidoStateResolver resolver = EstadosParaTeste.resolver();

        for (StatusPedido status : StatusPedido.values()) {
            PedidoState estado = resolver.estadoDe(status);
            assertThat(estado).as("estado de " + status).isNotNull();
            assertThat(estado.status()).isEqualTo(status);
        }
    }

    @Test
    void resolveOEstadoAPartirDoStatusAtualDoPedido() {
        PedidoStateResolver resolver = EstadosParaTeste.resolver();
        Pedido pedido = EstadosParaTeste.pedidoComStatus(StatusPedido.EM_PREPARACAO);

        assertThat(resolver.estadoDe(pedido).status()).isEqualTo(StatusPedido.EM_PREPARACAO);
    }

    @Test
    void usaOMesmoObjetoDeEstadoParaTodosOsPedidosDoMesmoStatus() {
        PedidoStateResolver resolver = EstadosParaTeste.resolver();
        Pedido um = EstadosParaTeste.pedidoComStatus(StatusPedido.CONFIRMADO);
        Pedido outro = EstadosParaTeste.pedidoComStatus(StatusPedido.CONFIRMADO);

        assertThat(resolver.estadoDe(um)).isSameAs(resolver.estadoDe(outro));
    }

    @Test
    void falhaAoIniciarQuandoUmStatusFicaSemEstado() {
        try {
            new PedidoStateResolver(EstadosParaTeste.todosExceto(StatusPedido.CANCELADO));
            fail("Deveria falhar por falta de estado");
        } catch (IllegalStateException esperado) {
            assertThat(esperado.getMessage()).contains("CANCELADO");
        }
    }

    @Test
    void falhaAoIniciarQuandoDoisEstadosRepresentamOMesmoStatus() {
        List<PedidoState> estados = EstadosParaTeste.todos();
        estados.add(new CanceladoState());
        try {
            new PedidoStateResolver(estados);
            fail("Deveria falhar por estado duplicado");
        } catch (IllegalStateException esperado) {
            assertThat(esperado.getMessage()).contains("CANCELADO");
        }
    }
}
