package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;

/**
 * Padrão Strategy: cada método de pagamento simulado é uma implementação desta interface.
 * Interface pequena (ISP): só informa qual método atende e processa a solicitação.
 * Contrato (LSP): processar nunca devolve null e sempre preenche status e referência.
 */
public interface PagamentoStrategy {

    /** Método de pagamento que esta estratégia atende; usado pelo registro para selecioná-la. */
    MetodoPagamento metodo();

    ResultadoPagamento processar(SolicitacaoPagamento solicitacao);
}
