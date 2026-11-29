package br.com.burgerexpress.pagamento.service.estrategia;

import br.com.burgerexpress.pagamento.dto.ResultadoSimulado;
import java.math.BigDecimal;

/**
 * Entrada comum a todas as estratégias. O valor vem do total do pedido calculado no servidor,
 * nunca do request. Não existe campo de cartão, CVV, senha ou dado bancário.
 */
public record SolicitacaoPagamento(Long pedidoId, BigDecimal valor, ResultadoSimulado resultadoSimulado) {
}
