package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.springframework.stereotype.Component;

/** Pedido criado, esperando o pagamento: pode ser confirmado ou cancelado. */
@Component
final class AguardandoPagamentoState extends PedidoStateBase {

    AguardandoPagamentoState() {
        super(StatusPedido.AGUARDANDO_PAGAMENTO);
    }

    @Override
    public void confirmarPagamento(Pedido pedido) {
        pedido.alterarStatus(StatusPedido.CONFIRMADO);
    }

    @Override
    public void cancelar(Pedido pedido) {
        pedido.alterarStatus(StatusPedido.CANCELADO);
    }
}
