package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Simulação de pagamento com cartão. Não recebe número, CVV, senha nem dado bancário:
 * "CARTAO" é só um rótulo de demonstração.
 */
@Component
public class CartaoPagamentoStrategy implements PagamentoStrategy {

    static final String PREFIXO_REFERENCIA = "CARTAO-SIM-";

    @Override
    public MetodoPagamento metodo() {
        return MetodoPagamento.CARTAO;
    }

    @Override
    public ResultadoPagamento processar(SolicitacaoPagamento solicitacao) {
        String referencia = PREFIXO_REFERENCIA + codigoCurto();
        return ResultadoPagamento.simulado(solicitacao.resultadoSimulado(), referencia);
    }

    private String codigoCurto() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
