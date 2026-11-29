package br.com.burgerexpress.pagamento.service;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.repository.PedidoRepository;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Adaptador: único ponto do módulo de pagamento que conhece o PedidoRepository para leitura.
 * Apenas lê; nunca altera o pedido.
 */
@Component
public class ConsultaPedidoParaPagamentoRepositorio implements ConsultaPedidoParaPagamento {

    private final PedidoRepository pedidoRepository;

    public ConsultaPedidoParaPagamentoRepositorio(PedidoRepository pedidoRepository) {
        this.pedidoRepository = pedidoRepository;
    }

    @Override
    public DadosPedidoPagamento buscar(Long pedidoId) {
        Optional<Pedido> pedido = pedidoRepository.findById(pedidoId);
        if (pedido.isEmpty()) {
            throw new RecursoNaoEncontradoException("Pedido com id " + pedidoId + " não encontrado.");
        }
        Pedido encontrado = pedido.get();
        return new DadosPedidoPagamento(pedidoId, encontrado.getStatus(), encontrado.getTotal());
    }
}
