package br.com.burgerexpress.entrega.repository;

import br.com.burgerexpress.entrega.entity.Entrega;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EntregaRepository extends JpaRepository<Entrega, Long> {

    boolean existsByPedidoId(Long pedidoId);

    Optional<Entrega> findByPedidoId(Long pedidoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Entrega e where e.id = :id")
    Optional<Entrega> buscarParaAtualizacao(@Param("id") Long id);
}
