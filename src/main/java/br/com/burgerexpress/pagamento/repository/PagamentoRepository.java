package br.com.burgerexpress.pagamento.repository;

import br.com.burgerexpress.pagamento.entity.Pagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import org.springframework.data.jpa.repository.JpaRepository;

/** Somente persistência: a decisão de "pode pagar ou não" fica no PagamentoService. */
public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    boolean existsByPedidoIdAndStatus(Long pedidoId, StatusPagamento status);
}
