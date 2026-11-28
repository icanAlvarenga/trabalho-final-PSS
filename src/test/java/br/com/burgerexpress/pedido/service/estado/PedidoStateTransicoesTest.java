package br.com.burgerexpress.pedido.service.estado;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

/**
 * Testa, para todos os status de origem, cada transição aceita e cada transição recusada.
 * Nenhuma regra do código de produção é repetida aqui: cada teste só diz de qual status a ação
 * parte e para qual status ela leva. Sem lambda nem stream.
 */
class PedidoStateTransicoesTest {

    private enum Acao { CONFIRMAR_PAGAMENTO, MARCAR_EM_ENTREGA, MARCAR_ENTREGUE, CANCELAR }

    private final PedidoStateResolver estados = EstadosParaTeste.resolver();

    @Test
    void confirmarPagamentoSoEhAceitoEmAguardandoPagamento() {
        verificar(Acao.CONFIRMAR_PAGAMENTO, StatusPedido.AGUARDANDO_PAGAMENTO, StatusPedido.CONFIRMADO);
    }

    @Test
    void marcarEmEntregaSoEhAceitoEmProntoParaEnvio() {
        verificar(Acao.MARCAR_EM_ENTREGA, StatusPedido.PRONTO_PARA_ENVIO, StatusPedido.EM_ENTREGA);
    }

    @Test
    void marcarEntregueSoEhAceitoEmEmEntrega() {
        verificar(Acao.MARCAR_ENTREGUE, StatusPedido.EM_ENTREGA, StatusPedido.ENTREGUE);
    }

    @Test
    void cancelarSoEhAceitoEmAguardandoPagamento() {
        verificar(Acao.CANCELAR, StatusPedido.AGUARDANDO_PAGAMENTO, StatusPedido.CANCELADO);
    }

    @Test
    void avancoManualSoEhAceitoDeConfirmadoParaEmPreparacaoEDeEmPreparacaoParaProntoParaEnvio() {
        for (StatusPedido origem : StatusPedido.values()) {
            for (StatusPedido destino : StatusPedido.values()) {
                Pedido pedido = EstadosParaTeste.pedidoComStatus(origem);
                PedidoState estado = estados.estadoDe(pedido);
                if (avancoManualPermitido(origem, destino)) {
                    estado.avancarManualmente(pedido, destino);
                    assertThat(pedido.getStatus()).as(origem + " -> " + destino).isEqualTo(destino);
                } else {
                    try {
                        estado.avancarManualmente(pedido, destino);
                        fail("Deveria recusar " + origem + " -> " + destino);
                    } catch (TransicaoInvalidaException esperado) {
                        assertThat(pedido.getStatus()).as(origem + " -> " + destino).isEqualTo(origem);
                        assertThat(esperado.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    }
                }
            }
        }
    }

    @Test
    void avancoManualNuncaLevaParaEmEntregaEntregueOuCancelado() {
        StatusPedido[] reservados = {StatusPedido.EM_ENTREGA, StatusPedido.ENTREGUE, StatusPedido.CANCELADO};
        for (StatusPedido origem : StatusPedido.values()) {
            for (StatusPedido destino : reservados) {
                Pedido pedido = EstadosParaTeste.pedidoComStatus(origem);
                try {
                    estados.estadoDe(pedido).avancarManualmente(pedido, destino);
                    fail("Deveria recusar " + origem + " -> " + destino);
                } catch (TransicaoInvalidaException esperado) {
                    assertThat(pedido.getStatus()).isEqualTo(origem);
                }
            }
        }
    }

    @Test
    void percorreOFluxoCompletoPassandoPeloEstadoAtualDeCadaEtapa() {
        Pedido pedido = EstadosParaTeste.pedidoComStatus(StatusPedido.AGUARDANDO_PAGAMENTO);

        estados.estadoDe(pedido).confirmarPagamento(pedido);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
        estados.estadoDe(pedido).avancarManualmente(pedido, StatusPedido.EM_PREPARACAO);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PREPARACAO);
        estados.estadoDe(pedido).avancarManualmente(pedido, StatusPedido.PRONTO_PARA_ENVIO);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.PRONTO_PARA_ENVIO);
        estados.estadoDe(pedido).marcarEmEntrega(pedido);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_ENTREGA);
        estados.estadoDe(pedido).marcarEntregue(pedido);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.ENTREGUE);
    }

    @Test
    void mensagemDeCancelamentoRecusadoExplicaQuandoEPermitido() {
        Pedido pedido = EstadosParaTeste.pedidoComStatus(StatusPedido.CONFIRMADO);
        try {
            estados.estadoDe(pedido).cancelar(pedido);
            fail("Deveria recusar o cancelamento");
        } catch (TransicaoInvalidaException esperado) {
            assertThat(esperado.getMessage()).contains("CONFIRMADO").contains("AGUARDANDO_PAGAMENTO");
        }
    }

    @Test
    void cancelarPedidoJaCanceladoEhRecusado() {
        Pedido pedido = EstadosParaTeste.pedidoComStatus(StatusPedido.CANCELADO);
        try {
            estados.estadoDe(pedido).cancelar(pedido);
            fail("Deveria recusar o segundo cancelamento");
        } catch (TransicaoInvalidaException esperado) {
            assertThat(esperado.getMessage()).contains("já está cancelado");
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
        }
    }

    private boolean avancoManualPermitido(StatusPedido origem, StatusPedido destino) {
        boolean preparo = origem == StatusPedido.CONFIRMADO && destino == StatusPedido.EM_PREPARACAO;
        boolean pronto = origem == StatusPedido.EM_PREPARACAO && destino == StatusPedido.PRONTO_PARA_ENVIO;
        return preparo || pronto;
    }

    private void verificar(Acao acao, StatusPedido origemPermitida, StatusPedido destinoEsperado) {
        for (StatusPedido origem : StatusPedido.values()) {
            Pedido pedido = EstadosParaTeste.pedidoComStatus(origem);
            if (origem == origemPermitida) {
                executar(acao, pedido);
                assertThat(pedido.getStatus()).as(acao + " a partir de " + origem).isEqualTo(destinoEsperado);
            } else {
                try {
                    executar(acao, pedido);
                    fail(acao + " deveria ser recusada a partir de " + origem);
                } catch (TransicaoInvalidaException esperado) {
                    assertThat(pedido.getStatus()).as(acao + " a partir de " + origem).isEqualTo(origem);
                    assertThat(esperado.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(esperado.getMessage()).isNotBlank();
                }
            }
        }
    }

    private void executar(Acao acao, Pedido pedido) {
        PedidoState estado = estados.estadoDe(pedido);
        switch (acao) {
            case CONFIRMAR_PAGAMENTO:
                estado.confirmarPagamento(pedido);
                break;
            case MARCAR_EM_ENTREGA:
                estado.marcarEmEntrega(pedido);
                break;
            case MARCAR_ENTREGUE:
                estado.marcarEntregue(pedido);
                break;
            case CANCELAR:
                estado.cancelar(pedido);
                break;
            default:
                throw new IllegalArgumentException("Ação desconhecida: " + acao);
        }
    }
}
