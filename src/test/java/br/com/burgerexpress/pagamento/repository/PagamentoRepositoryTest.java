package br.com.burgerexpress.pagamento.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import br.com.burgerexpress.pagamento.entity.Pagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

@DataJpaTest
class PagamentoRepositoryTest {

    @Autowired
    private PagamentoRepository repository;

    private Pagamento novo(Long pedidoId, StatusPagamento status) {
        return new Pagamento(pedidoId, MetodoPagamento.PIX, status, new BigDecimal("59.90"), "PIX-SIM-TESTE");
    }

    @Test
    void salvaEConsultaPagamentoPorId() {
        Pagamento salvo = repository.saveAndFlush(novo(10L, StatusPagamento.APROVADO));

        Optional<Pagamento> encontrado = repository.findById(salvo.getId());

        assertTrue(encontrado.isPresent());
        assertNotNull(encontrado.get().getDataCriacao());
        assertEquals(10L, encontrado.get().getPedidoId());
        assertEquals(MetodoPagamento.PIX, encontrado.get().getMetodo());
        assertEquals(0, new BigDecimal("59.90").compareTo(encontrado.get().getValor()));
    }

    @Test
    void identificaPagamentoAprovadoDoPedido() {
        repository.saveAndFlush(novo(10L, StatusPagamento.APROVADO));

        assertTrue(repository.existsByPedidoIdAndStatus(10L, StatusPagamento.APROVADO));
    }

    @Test
    void pagamentoRecusadoNaoContaComoAprovado() {
        repository.saveAndFlush(novo(10L, StatusPagamento.RECUSADO));

        assertFalse(repository.existsByPedidoIdAndStatus(10L, StatusPagamento.APROVADO));
    }

    @Test
    void pagamentoDeOutroPedidoNaoContaParaEstePedido() {
        repository.saveAndFlush(novo(11L, StatusPagamento.APROVADO));

        assertFalse(repository.existsByPedidoIdAndStatus(10L, StatusPagamento.APROVADO));
    }
}
