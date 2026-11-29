package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;

class CartaoPagamentoStrategyTest extends PagamentoStrategyContratoTest {

    @Override
    protected PagamentoStrategy criarEstrategia() {
        return new CartaoPagamentoStrategy();
    }

    @Override
    protected MetodoPagamento metodoEsperado() {
        return MetodoPagamento.CARTAO;
    }

    @Override
    protected String prefixoReferenciaEsperado() {
        return CartaoPagamentoStrategy.PREFIXO_REFERENCIA;
    }
}
