package br.com.burgerexpress.pagamento.service;

import static org.mockito.Mockito.verify;

import br.com.burgerexpress.pedido.service.PedidoWorkflowService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConfirmacaoPagamentoWorkflowTest {

    @Mock
    private PedidoWorkflowService pedidoWorkflowService;

    @Test
    void delegaAConfirmacaoAoWorkflowDoPedido() {
        ConfirmacaoPagamentoPedido confirmacao = new ConfirmacaoPagamentoWorkflow(pedidoWorkflowService);

        confirmacao.confirmar(3L);

        verify(pedidoWorkflowService).confirmarPagamento(3L);
    }
}
