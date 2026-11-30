package br.com.burgerexpress.pedido.service;

import br.com.burgerexpress.pedido.dto.PedidoResponse;
import br.com.burgerexpress.pedido.entity.ItemPedido;
import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.repository.PedidoRepository;
import br.com.burgerexpress.pedido.service.estado.PedidoState;
import br.com.burgerexpress.pedido.service.estado.PedidoStateResolver;
import br.com.burgerexpress.shared.exception.DadosInvalidosException;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contexto do padrão State: carrega o pedido, entrega a ação ao estado atual e grava o resultado.
 * Não contém regras de transição (elas ficam nas classes PedidoState); só orquestra e cuida da
 * transação e da devolução de estoque no cancelamento.
 */
@Service
public class PedidoWorkflowService {

    private final PedidoRepository pedidoRepository;
    private final PedidoStateResolver estados;
    private final DevolucaoEstoquePedido devolucaoEstoque;
    private final PedidoConsulta pedidoConsulta;

    public PedidoWorkflowService(PedidoRepository pedidoRepository, PedidoStateResolver estados,
                                 DevolucaoEstoquePedido devolucaoEstoque, PedidoConsulta pedidoConsulta) {
        this.pedidoRepository = pedidoRepository;
        this.estados = estados;
        this.devolucaoEstoque = devolucaoEstoque;
        this.pedidoConsulta = pedidoConsulta;
    }

    /** Contrato para o módulo de pagamento: AGUARDANDO_PAGAMENTO -> CONFIRMADO. */
    @Transactional
    public void confirmarPagamento(Long pedidoId) {
        Pedido pedido = buscarParaAtualizacao(pedidoId);
        estadoAtual(pedido).confirmarPagamento(pedido);
        pedidoRepository.save(pedido);
    }

    /** Contrato para o módulo de entrega: PRONTO_PARA_ENVIO -> EM_ENTREGA. */
    @Transactional
    public void marcarEmEntrega(Long pedidoId) {
        Pedido pedido = buscarParaAtualizacao(pedidoId);
        estadoAtual(pedido).marcarEmEntrega(pedido);
        pedidoRepository.save(pedido);
    }

    /** Contrato para o módulo de entrega: EM_ENTREGA -> ENTREGUE. */
    @Transactional
    public void marcarEntregue(Long pedidoId) {
        Pedido pedido = buscarParaAtualizacao(pedidoId);
        estadoAtual(pedido).marcarEntregue(pedido);
        pedidoRepository.save(pedido);
    }

    /** Avanço manual da cozinha: CONFIRMADO -> EM_PREPARACAO -> PRONTO_PARA_ENVIO. */
    @Transactional
    public PedidoResponse avancarStatus(Long pedidoId, StatusPedido destino) {
        if (destino == null) {
            throw new DadosInvalidosException("status é obrigatório.");
        }
        Pedido pedido = buscarParaAtualizacao(pedidoId);
        estadoAtual(pedido).avancarManualmente(pedido, destino);
        pedidoRepository.save(pedido);
        return pedidoConsulta.buscarPorId(pedidoId);
    }

    /**
     * Cancela o pedido (somente em AGUARDANDO_PAGAMENTO) e devolve o estoque dos itens. Tudo na mesma
     * transação: se a devolução falhar, o cancelamento também é desfeito. O estoque só é devolvido
     * depois que o estado aceita o cancelamento, e um pedido já cancelado é recusado antes disso,
     * então a devolução acontece no máximo uma vez.
     */
    @Transactional
    public PedidoResponse cancelar(Long pedidoId) {
        Pedido pedido = buscarParaAtualizacao(pedidoId);
        estadoAtual(pedido).cancelar(pedido);
        pedidoRepository.save(pedido);
        for (ItemPedido item : pedido.getItens()) {
            devolucaoEstoque.devolverEstoque(item.getProdutoId(), item.getQuantidade());
        }
        return pedidoConsulta.buscarPorId(pedidoId);
    }

    private PedidoState estadoAtual(Pedido pedido) {
        return estados.estadoDe(pedido);
    }

    private Pedido buscarParaAtualizacao(Long pedidoId) {
        if (pedidoId == null || pedidoId <= 0) {
            throw new DadosInvalidosException("pedidoId deve ser um número inteiro positivo.");
        }
        Optional<Pedido> pedido = pedidoRepository.buscarParaAtualizacao(pedidoId);
        if (pedido.isEmpty()) {
            throw new RecursoNaoEncontradoException("Pedido com id " + pedidoId + " não encontrado.");
        }
        return pedido.get();
    }
}
