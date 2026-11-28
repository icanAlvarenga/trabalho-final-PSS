package br.com.burgerexpress.pedido.service.estado;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;

/**
 * Comportamento padrão dos estados: toda ação é recusada. Cada estado concreto sobrescreve apenas
 * as ações que realmente permite, então as regras de transição ficam dentro de cada estado.
 */
abstract class PedidoStateBase implements PedidoState {

    private final StatusPedido status;

    protected PedidoStateBase(StatusPedido status) {
        this.status = status;
    }

    @Override
    public final StatusPedido status() {
        return status;
    }

    @Override
    public void confirmarPagamento(Pedido pedido) {
        throw recusar("confirmar o pagamento de um pedido");
    }

    @Override
    public void avancarManualmente(Pedido pedido, StatusPedido destino) {
        throw new TransicaoInvalidaException("Não é possível alterar o status do pedido de " + status
                + " para " + destino + " por esta rota.");
    }

    @Override
    public void marcarEmEntrega(Pedido pedido) {
        throw recusar("iniciar a entrega de um pedido");
    }

    @Override
    public void marcarEntregue(Pedido pedido) {
        throw recusar("concluir a entrega de um pedido");
    }

    @Override
    public void cancelar(Pedido pedido) {
        throw new TransicaoInvalidaException("Não é possível cancelar um pedido com status " + status
                + ". O cancelamento só é permitido enquanto o pedido está "
                + StatusPedido.AGUARDANDO_PAGAMENTO + ".");
    }

    protected final TransicaoInvalidaException recusar(String acao) {
        return new TransicaoInvalidaException("Não é possível " + acao + " com status " + status + ".");
    }
}
