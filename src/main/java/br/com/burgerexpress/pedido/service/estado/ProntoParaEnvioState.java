package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import org.springframework.stereotype.Component;

/** Pedido pronto: só o módulo de entrega o leva adiante, quando a entrega sai para a rota. */
@Component
final class ProntoParaEnvioState extends PedidoStateBase {

    ProntoParaEnvioState() {
        super(StatusPedido.PRONTO_PARA_ENVIO);
    }

    @Override
    public void marcarEmEntrega(Pedido pedido) {
        pedido.alterarStatus(StatusPedido.EM_ENTREGA);
    }
}
