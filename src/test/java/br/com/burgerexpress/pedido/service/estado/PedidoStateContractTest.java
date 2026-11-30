package br.com.burgerexpress.pedido.service.estado;

import static org.assertj.core.api.Assertions.assertThat;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Teste de contrato (LSP): qualquer implementação de PedidoState pode ser usada no lugar de outra.
 * Para toda ação, o estado ou aplica a transição ou lança TransicaoInvalidaException sem alterar o
 * pedido; nunca outro tipo de exceção e nunca um status nulo.
 */
class PedidoStateContractTest {

    private enum Acao { CONFIRMAR_PAGAMENTO, AVANCAR_MANUALMENTE, MARCAR_EM_ENTREGA, MARCAR_ENTREGUE, CANCELAR }

    @Test
    void cadaStatusTemExatamenteUmEstadoQueInformaOStatusQueRepresenta() {
        Set<StatusPedido> vistos = EnumSet.noneOf(StatusPedido.class);
        for (PedidoState estado : EstadosParaTeste.todos()) {
            assertThat(estado.status()).isNotNull();
            assertThat(vistos.add(estado.status())).as("estado repetido para " + estado.status()).isTrue();
        }
        assertThat(vistos).containsExactlyInAnyOrder(StatusPedido.values());
    }

    @Test
    void qualquerAcaoOuAplicaATransicaoOuRecusaSemAlterarOPedido() {
        List<PedidoState> estados = EstadosParaTeste.todos();
        for (PedidoState estado : estados) {
            for (Acao acao : Acao.values()) {
                if (acao == Acao.AVANCAR_MANUALMENTE) {
                    for (StatusPedido destino : StatusPedido.values()) {
                        verificarContrato(estado, acao, destino);
                    }
                } else {
                    verificarContrato(estado, acao, null);
                }
            }
        }
    }

    private void verificarContrato(PedidoState estado, Acao acao, StatusPedido destino) {
        StatusPedido origem = estado.status();
        Pedido pedido = EstadosParaTeste.pedidoComStatus(origem);
        String contexto = origem + " / " + acao + (destino == null ? "" : " / " + destino);

        try {
            executar(estado, acao, pedido, destino);
        } catch (TransicaoInvalidaException recusada) {
            assertThat(pedido.getStatus()).as("recusa não pode alterar o pedido: " + contexto).isEqualTo(origem);
            assertThat(recusada.getMessage()).as("mensagem da recusa: " + contexto).isNotBlank();
            return;
        }
        assertThat(pedido.getStatus()).as("transição aceita: " + contexto).isNotNull().isNotEqualTo(origem);
    }

    private void executar(PedidoState estado, Acao acao, Pedido pedido, StatusPedido destino) {
        switch (acao) {
            case CONFIRMAR_PAGAMENTO:
                estado.confirmarPagamento(pedido);
                break;
            case AVANCAR_MANUALMENTE:
                estado.avancarManualmente(pedido, destino);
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
