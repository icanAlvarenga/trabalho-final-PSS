package br.com.burgerexpress.pedido.repository;

import br.com.burgerexpress.pedido.entity.Pedido;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    @Override
    @EntityGraph(attributePaths = "itens")
    Optional<Pedido> findById(Long id);

    @EntityGraph(attributePaths = "itens")
    List<Pedido> findByClienteIdOrderByIdDesc(Long clienteId);

    boolean existsByClienteId(Long clienteId);

    /**
     * Busca o pedido com bloqueio de escrita, para que duas mudanças de status simultâneas
     * no mesmo pedido sejam serializadas (evita, por exemplo, devolver o estoque duas vezes).
     * Deve ser chamado dentro de uma transação.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> buscarParaAtualizacao(@Param("id") Long id);
}
