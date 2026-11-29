package br.com.burgerexpress.pagamento.service;

/**
 * Contrato que o PagamentoService consome para ler o pedido (ISP: uma única capacidade).
 * Contrato: devolve os dados do pedido ou lança RecursoNaoEncontradoException (404) se ele não existir.
 */
public interface ConsultaPedidoParaPagamento {

    DadosPedidoPagamento buscar(Long pedidoId);
}
