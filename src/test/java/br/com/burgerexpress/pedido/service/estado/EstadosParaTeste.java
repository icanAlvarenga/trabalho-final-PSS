package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import java.util.ArrayList;
import java.util.List;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Apoio dos testes: cria os estados concretos (que são visíveis só neste pacote) e pedidos em
 * qualquer status, sem lambda nem stream.
 */
public final class EstadosParaTeste {

    private EstadosParaTeste() {
    }

    public static List<PedidoState> todos() {
        List<PedidoState> estados = new ArrayList<>();
        estados.add(new AguardandoPagamentoState());
        estados.add(new ConfirmadoState());
        estados.add(new EmPreparacaoState());
        estados.add(new ProntoParaEnvioState());
        estados.add(new EmEntregaState());
        estados.add(new EntregueState());
        estados.add(new CanceladoState());
        return estados;
    }

    public static List<PedidoState> todosExceto(StatusPedido excluido) {
        List<PedidoState> estados = new ArrayList<>();
        for (PedidoState estado : todos()) {
            if (estado.status() != excluido) {
                estados.add(estado);
            }
        }
        return estados;
    }

    public static PedidoStateResolver resolver() {
        return new PedidoStateResolver(todos());
    }

    public static Pedido pedidoComStatus(StatusPedido status) {
        Pedido pedido = new Pedido(1L, 1L, null);
        ReflectionTestUtils.setField(pedido, "id", 1L);
        pedido.alterarStatus(status);
        return pedido;
    }
}
