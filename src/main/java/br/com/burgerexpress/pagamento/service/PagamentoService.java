package br.com.burgerexpress.pagamento.service;

import br.com.burgerexpress.pagamento.dto.PagamentoRequest;
import br.com.burgerexpress.pagamento.dto.PagamentoResponse;
import br.com.burgerexpress.pagamento.entity.Pagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import br.com.burgerexpress.pagamento.repository.PagamentoRepository;
import br.com.burgerexpress.pagamento.service.estrategia.PagamentoStrategy;
import br.com.burgerexpress.pagamento.service.estrategia.RegistroEstrategiasPagamento;
import br.com.burgerexpress.pagamento.service.estrategia.ResultadoPagamento;
import br.com.burgerexpress.pagamento.service.estrategia.SolicitacaoPagamento;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.shared.exception.ConflitoException;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Contexto do padrão Strategy: valida se o pedido pode receber pagamento, escolhe a estratégia pelo método
 * informado, delega o processamento a ela e grava o resultado. Não conhece PIX nem CARTAO: novos métodos
 * entram como novas estratégias, sem alterar esta classe (OCP). Depende só de abstrações (DIP).
 *
 * <p>Pagamento aprovado confirma o pedido pelo contrato do módulo de pedidos; recusado apenas é registrado.
 * Tudo na mesma transação: se a confirmação do pedido falhar, o registro do pagamento também é desfeito.
 */
@Service
public class PagamentoService {

    private final PagamentoRepository pagamentoRepository;
    private final ConsultaPedidoParaPagamento consultaPedido;
    private final ConfirmacaoPagamentoPedido confirmacaoPedido;
    private final RegistroEstrategiasPagamento estrategias;
    private final PagamentoMapper mapper;

    public PagamentoService(PagamentoRepository pagamentoRepository, ConsultaPedidoParaPagamento consultaPedido,
                            ConfirmacaoPagamentoPedido confirmacaoPedido, RegistroEstrategiasPagamento estrategias,
                            PagamentoMapper mapper) {
        this.pagamentoRepository = pagamentoRepository;
        this.consultaPedido = consultaPedido;
        this.confirmacaoPedido = confirmacaoPedido;
        this.estrategias = estrategias;
        this.mapper = mapper;
    }

    @Transactional
    public PagamentoResponse processarPagamento(Long pedidoId, PagamentoRequest request) {
        DadosPedidoPagamento pedido = consultaPedido.buscar(pedidoId);
        validarPedidoAceitaPagamento(pedido);

        PagamentoStrategy estrategia = estrategias.obter(request.metodo());
        SolicitacaoPagamento solicitacao =
                new SolicitacaoPagamento(pedido.id(), pedido.total(), request.resultadoSimulado());
        ResultadoPagamento resultado = estrategia.processar(solicitacao);

        Pagamento pagamento = pagamentoRepository.save(new Pagamento(
                pedido.id(), request.metodo(), resultado.status(), pedido.total(), resultado.referenciaSimulada()));

        if (resultado.aprovado()) {
            confirmacaoPedido.confirmar(pedido.id());
        }
        return mapper.paraResponse(pagamento);
    }

    @Transactional(readOnly = true)
    public PagamentoResponse consultarPagamento(Long id) {
        Optional<Pagamento> pagamento = pagamentoRepository.findById(id);
        if (pagamento.isEmpty()) {
            throw new RecursoNaoEncontradoException("Pagamento com id " + id + " não encontrado.");
        }
        return mapper.paraResponse(pagamento.get());
    }

    private void validarPedidoAceitaPagamento(DadosPedidoPagamento pedido) {
        if (pagamentoRepository.existsByPedidoIdAndStatus(pedido.id(), StatusPagamento.APROVADO)) {
            throw new PagamentoDuplicadoException(pedido.id());
        }
        if (pedido.status() != StatusPedido.AGUARDANDO_PAGAMENTO) {
            throw new ConflitoException("O pedido " + pedido.id() + " está em " + pedido.status()
                    + " e não aceita pagamento; somente pedidos em AGUARDANDO_PAGAMENTO.");
        }
    }
}
