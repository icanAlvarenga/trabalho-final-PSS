package br.com.burgerexpress.pagamento.dto;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import jakarta.validation.constraints.NotNull;

/**
 * Entrada do pagamento SIMULADO. Só recebe o método (rótulo) e o resultado simulado: não há campo para
 * número de cartão, CVV, senha, dado bancário nem valor (o valor é o total do pedido, calculado no servidor).
 */
public record PagamentoRequest(
        @NotNull(message = "é obrigatório (PIX ou CARTAO)") MetodoPagamento metodo,
        @NotNull(message = "é obrigatório (APROVADO ou RECUSADO) e serve apenas para simulação")
        ResultadoSimulado resultadoSimulado) {
}
