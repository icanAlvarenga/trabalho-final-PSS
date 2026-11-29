package br.com.burgerexpress.pagamento.dto;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import java.math.BigDecimal;
import java.time.Instant;

/** Saída do pagamento. O campo aviso deixa explícito que se trata de uma simulação acadêmica. */
public record PagamentoResponse(
        Long id,
        Long pedidoId,
        MetodoPagamento metodo,
        StatusPagamento status,
        BigDecimal valor,
        Instant dataCriacao,
        String referenciaSimulada,
        String aviso) {
}
