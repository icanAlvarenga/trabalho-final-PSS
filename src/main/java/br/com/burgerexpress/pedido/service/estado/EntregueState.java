package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.springframework.stereotype.Component;

/** Estado final: o pedido foi entregue e nenhuma ação é permitida. */
@Component
final class EntregueState extends PedidoStateBase {

    EntregueState() {
        super(StatusPedido.ENTREGUE);
    }
}
