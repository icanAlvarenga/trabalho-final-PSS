package br.com.burgerexpress.pagamento.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import br.com.burgerexpress.pagamento.dto.PagamentoResponse;
import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import br.com.burgerexpress.pagamento.entity.Pagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PagamentoMapperImplTest {

    private final PagamentoMapper mapper = new PagamentoMapperImpl();

    @Test
    void convertePagamentoEmResponseComAvisoDeSimulacao() {
        Pagamento pagamento = new Pagamento(7L, MetodoPagamento.CARTAO, StatusPagamento.RECUSADO,
                new BigDecimal("42.50"), "CARTAO-SIM-ABC12345");

        PagamentoResponse response = mapper.paraResponse(pagamento);

        assertNull(response.id());
        assertEquals(7L, response.pedidoId());
        assertEquals(MetodoPagamento.CARTAO, response.metodo());
        assertEquals(StatusPagamento.RECUSADO, response.status());
        assertEquals(0, new BigDecimal("42.50").compareTo(response.valor()));
        assertEquals(pagamento.getDataCriacao(), response.dataCriacao());
        assertEquals("CARTAO-SIM-ABC12345", response.referenciaSimulada());
        assertEquals(PagamentoMapperImpl.AVISO_SIMULACAO, response.aviso());
    }
}
