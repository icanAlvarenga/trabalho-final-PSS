package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.springframework.stereotype.Component;

/** Pedido em preparo: o próximo passo é ficar pronto para envio. */
@Component
final class EmPreparacaoState extends PedidoStateBase {

    EmPreparacaoState() {
        super(StatusPedido.EM_PREPARACAO);
    }

    @Override
    public void avancarManualmente(Pedido pedido, StatusPedido destino) {
        if (destino == StatusPedido.PRONTO_PARA_ENVIO) {
            pedido.alterarStatus(StatusPedido.PRONTO_PARA_ENVIO);
            return;
        }
        super.avancarManualmente(pedido, destino);
    }
}
