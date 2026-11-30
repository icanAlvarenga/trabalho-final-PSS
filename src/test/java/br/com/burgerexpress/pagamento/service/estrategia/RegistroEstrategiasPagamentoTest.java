package br.com.burgerexpress.pagamento.service.estrategia;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.fail;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import br.com.burgerexpress.shared.exception.DadosInvalidosException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegistroEstrategiasPagamentoTest {

    private final PixPagamentoStrategy pix = new PixPagamentoStrategy();
    private final CartaoPagamentoStrategy cartao = new CartaoPagamentoStrategy();

    @Test
    void selecionaAEstrategiaDoMetodoInformado() {
        RegistroEstrategiasPagamento registro = new RegistroEstrategiasPagamento(List.of(pix, cartao));

        assertSame(pix, registro.obter(MetodoPagamento.PIX));
        assertSame(cartao, registro.obter(MetodoPagamento.CARTAO));
    }

    @Test
    void metodoSemEstrategiaGeraErroDeDadosInvalidos() {
        RegistroEstrategiasPagamento registro = new RegistroEstrategiasPagamento(List.of(pix));

        try {
            registro.obter(MetodoPagamento.CARTAO);
            fail("Era esperado DadosInvalidosException para método sem estratégia.");
        } catch (DadosInvalidosException esperado) {
            // comportamento esperado
        }
    }

    @Test
    void metodoNuloGeraErroDeDadosInvalidos() {
        RegistroEstrategiasPagamento registro = new RegistroEstrategiasPagamento(List.of(pix, cartao));

        try {
            registro.obter(null);
            fail("Era esperado DadosInvalidosException para método nulo.");
        } catch (DadosInvalidosException esperado) {
            // comportamento esperado
        }
    }

    @Test
    void duasEstrategiasParaOMesmoMetodoImpedemAInicializacao() {
        List<PagamentoStrategy> duplicadas = new ArrayList<>();
        duplicadas.add(pix);
        duplicadas.add(new PixPagamentoStrategy());

        try {
            new RegistroEstrategiasPagamento(duplicadas);
            fail("Era esperado IllegalStateException para estratégias duplicadas.");
        } catch (IllegalStateException esperado) {
            // comportamento esperado
        }
    }

    @Test
    void umaNovaEstrategiaEhUsadaSemAlterarORegistro() {
        PagamentoStrategy cartaoFalso = new EstrategiaFalsaParaCartao();

        RegistroEstrategiasPagamento registro = new RegistroEstrategiasPagamento(List.of(pix, cartaoFalso));

        assertSame(cartaoFalso, registro.obter(MetodoPagamento.CARTAO));
    }

    /** Implementação de teste: prova que qualquer classe que cumpra o contrato entra no registro (OCP/LSP). */
    private static class EstrategiaFalsaParaCartao implements PagamentoStrategy {

        @Override
        public MetodoPagamento metodo() {
            return MetodoPagamento.CARTAO;
        }

        @Override
        public ResultadoPagamento processar(SolicitacaoPagamento solicitacao) {
            return new ResultadoPagamento(StatusPagamento.APROVADO, "FALSA-1");
        }
    }
}
