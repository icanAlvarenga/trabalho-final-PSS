package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Simulação de pagamento via PIX. Não acessa nenhum banco nem provedor real. */
@Component
public class PixPagamentoStrategy implements PagamentoStrategy {

    static final String PREFIXO_REFERENCIA = "PIX-SIM-";

    @Override
    public MetodoPagamento metodo() {
        return MetodoPagamento.PIX;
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
