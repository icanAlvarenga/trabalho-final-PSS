package br.com.burgerexpress.pagamento.service;

import br.com.burgerexpress.pagamento.dto.PagamentoResponse;
import br.com.burgerexpress.pagamento.entity.Pagamento;

/** Converte a entidade em DTO de saída; a entidade JPA nunca é devolvida pela API. */
public interface PagamentoMapper {

    PagamentoResponse paraResponse(Pagamento pagamento);
}
