package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.springframework.stereotype.Component;

/** Pagamento confirmado: a cozinha pode iniciar o preparo. */
@Component
final class ConfirmadoState extends PedidoStateBase {

    ConfirmadoState() {
        super(StatusPedido.CONFIRMADO);
    }

    @Override
    public void avancarManualmente(Pedido pedido, StatusPedido destino) {
        if (destino == StatusPedido.EM_PREPARACAO) {
            pedido.alterarStatus(StatusPedido.EM_PREPARACAO);
            return;
        }
        super.avancarManualmente(pedido, destino);
    }
}
