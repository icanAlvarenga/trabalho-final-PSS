package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.springframework.stereotype.Component;

/** Pedido a caminho do cliente: só termina quando o módulo de entrega marca como entregue. */
@Component
final class EmEntregaState extends PedidoStateBase {

    EmEntregaState() {
        super(StatusPedido.EM_ENTREGA);
    }

    @Override
    public void marcarEntregue(Pedido pedido) {
        pedido.alterarStatus(StatusPedido.ENTREGUE);
    }
}
