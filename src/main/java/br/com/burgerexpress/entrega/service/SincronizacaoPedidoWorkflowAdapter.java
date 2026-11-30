package br.com.burgerexpress.entrega.service;

import br.com.burgerexpress.pedido.service.PedidoWorkflowService;
import org.springframework.stereotype.Component;

@Component
class SincronizacaoPedidoWorkflowAdapter implements SincronizacaoPedidoEntrega {

    private final PedidoWorkflowService pedidoWorkflowService;

    SincronizacaoPedidoWorkflowAdapter(PedidoWorkflowService pedidoWorkflowService) {
        this.pedidoWorkflowService = pedidoWorkflowService;
    }

    @Override
    public void marcarEmEntrega(Long pedidoId) {
        pedidoWorkflowService.marcarEmEntrega(pedidoId);
    }

    @Override
    public void marcarEntregue(Long pedidoId) {
        pedidoWorkflowService.marcarEntregue(pedidoId);
    }
}