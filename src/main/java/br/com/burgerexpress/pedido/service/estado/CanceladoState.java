package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.springframework.stereotype.Component;

/** Estado final: o pedido foi cancelado e nenhuma ação é permitida. */
@Component
final class CanceladoState extends PedidoStateBase {

    CanceladoState() {
        super(StatusPedido.CANCELADO);
    }

    @Override
    public void cancelar(Pedido pedido) {
        throw new TransicaoInvalidaException("O pedido já está cancelado.");
    }
}
