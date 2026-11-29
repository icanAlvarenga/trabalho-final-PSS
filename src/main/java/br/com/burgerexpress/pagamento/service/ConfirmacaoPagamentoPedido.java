package br.com.burgerexpress.pagamento.service;

/**
 * Contrato que o PagamentoService consome para confirmar o pedido após um pagamento aprovado
 * (ISP: uma única capacidade). O módulo de pagamento nunca altera o status do pedido diretamente.
 */
public interface ConfirmacaoPagamentoPedido {

    void confirmar(Long pedidoId);
}
