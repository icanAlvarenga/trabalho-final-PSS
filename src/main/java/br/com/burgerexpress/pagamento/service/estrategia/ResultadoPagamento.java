package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.dto.ResultadoSimulado;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;

/** Saída padronizada: toda estratégia devolve o mesmo tipo, o que garante a substituição (LSP). */
public record ResultadoPagamento(StatusPagamento status, String referenciaSimulada) {

    /** Converte o resultado simulado pedido na requisição no status que será gravado. */
    public static ResultadoPagamento simulado(ResultadoSimulado resultado, String referenciaSimulada) {
        if (resultado == ResultadoSimulado.APROVADO) {
            return new ResultadoPagamento(StatusPagamento.APROVADO, referenciaSimulada);
        }
        return new ResultadoPagamento(StatusPagamento.RECUSADO, referenciaSimulada);
    }

    public boolean aprovado() {
        return status == StatusPagamento.APROVADO;
    }
}
