package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;

class PixPagamentoStrategyTest extends PagamentoStrategyContratoTest {

    @Override
    protected PagamentoStrategy criarEstrategia() {
        return new PixPagamentoStrategy();
    }

    @Override
    protected MetodoPagamento metodoEsperado() {
        return MetodoPagamento.PIX;
    }

    @Override
    protected String prefixoReferenciaEsperado() {
        return PixPagamentoStrategy.PREFIXO_REFERENCIA;
    }
}
