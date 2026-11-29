package br.com.burgerexpress.pagamento.service;

import br.com.burgerexpress.pedido.service.PedidoWorkflowService;
import org.springframework.stereotype.Component;

/**
 * Adaptador: delega ao contrato confirmarPagamento(id) do PedidoWorkflowService. A regra de transição
 * (AGUARDANDO_PAGAMENTO -> CONFIRMADO) continua nas classes de estado do módulo de pedidos.
 */
@Component
public class ConfirmacaoPagamentoWorkflow implements ConfirmacaoPagamentoPedido {

    private final PedidoWorkflowService pedidoWorkflowService;

    public ConfirmacaoPagamentoWorkflow(PedidoWorkflowService pedidoWorkflowService) {
        this.pedidoWorkflowService = pedidoWorkflowService;
    }

    @Override
    public void confirmar(Long pedidoId) {
        pedidoWorkflowService.confirmarPagamento(pedidoId);
    }
}
