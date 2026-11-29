package br.com.burgerexpress.pagamento.service.estrategia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.burgerexpress.pagamento.dto.ResultadoSimulado;
import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Contrato que TODA PagamentoStrategy deve cumprir. Cada estratégia concreta estende esta classe e
 * roda os mesmos testes: se uma implementação quebrar o contrato, o teste dela falha (LSP).
 */
abstract class PagamentoStrategyContratoTest {

    protected abstract PagamentoStrategy criarEstrategia();

    protected abstract MetodoPagamento metodoEsperado();

    protected abstract String prefixoReferenciaEsperado();

    private SolicitacaoPagamento solicitacao(ResultadoSimulado resultado) {
        return new SolicitacaoPagamento(1L, new BigDecimal("59.90"), resultado);
    }

    @Test
    void informaOMetodoQueAtende() {
        assertEquals(metodoEsperado(), criarEstrategia().metodo());
    }

    @Test
    void aprovaQuandoASimulacaoForAprovado() {
        ResultadoPagamento resultado = criarEstrategia().processar(solicitacao(ResultadoSimulado.APROVADO));

        assertEquals(StatusPagamento.APROVADO, resultado.status());
        assertTrue(resultado.aprovado());
    }

    @Test
    void recusaQuandoASimulacaoForRecusado() {
        ResultadoPagamento resultado = criarEstrategia().processar(solicitacao(ResultadoSimulado.RECUSADO));

        assertEquals(StatusPagamento.RECUSADO, resultado.status());
        assertFalse(resultado.aprovado());
    }

    @Test
    void semprePreencheReferenciaSimulada() {
        ResultadoPagamento resultado = criarEstrategia().processar(solicitacao(ResultadoSimulado.APROVADO));

        assertNotNull(resultado.referenciaSimulada());
        assertTrue(resultado.referenciaSimulada().startsWith(prefixoReferenciaEsperado()));
    }
}
