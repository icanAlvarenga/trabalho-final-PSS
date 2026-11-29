package br.com.burgerexpress.pagamento.service;

import br.com.burgerexpress.pagamento.dto.PagamentoResponse;
import br.com.burgerexpress.pagamento.entity.Pagamento;
import org.springframework.stereotype.Component;

@Component
public class PagamentoMapperImpl implements PagamentoMapper {

    static final String AVISO_SIMULACAO =
            "Pagamento SIMULADO para fins acadêmicos. Nenhum dado financeiro real foi coletado ou processado.";

    @Override
    public PagamentoResponse paraResponse(Pagamento pagamento) {
        return new PagamentoResponse(
                pagamento.getId(),
                pagamento.getPedidoId(),
                pagamento.getMetodo(),
                pagamento.getStatus(),
                pagamento.getValor(),
                pagamento.getDataCriacao(),
                pagamento.getReferenciaSimulada(),
                AVISO_SIMULACAO);
    }
}
