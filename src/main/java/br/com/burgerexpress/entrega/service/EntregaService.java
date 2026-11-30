package br.com.burgerexpress.entrega.service;

import br.com.burgerexpress.entrega.dto.CriarEntregaRequest;
import br.com.burgerexpress.entrega.dto.EntregaResponse;
import br.com.burgerexpress.entrega.entity.Entrega;
import br.com.burgerexpress.entrega.entity.StatusEntrega;
import br.com.burgerexpress.entrega.repository.EntregaRepository;
import br.com.burgerexpress.pedido.dto.PedidoResponse;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.service.PedidoConsulta;
import br.com.burgerexpress.shared.exception.ConflitoException;
import br.com.burgerexpress.shared.exception.DadosInvalidosException;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EntregaService {

    private final EntregaRepository entregaRepository;
    private final PedidoConsulta pedidoConsulta;
    private final SincronizacaoPedidoEntrega sincronizacaoPedido;

    public EntregaService(EntregaRepository entregaRepository,
                          PedidoConsulta pedidoConsulta,
                          SincronizacaoPedidoEntrega sincronizacaoPedido) {
        this.entregaRepository = entregaRepository;
        this.pedidoConsulta = pedidoConsulta;
        this.sincronizacaoPedido = sincronizacaoPedido;
    }

    @Transactional
    public EntregaResponse criarEntrega(Long pedidoId, CriarEntregaRequest request) {
        validarId(pedidoId, "pedidoId");

        PedidoResponse pedido = pedidoConsulta.buscarPorId(pedidoId);

        if (entregaRepository.existsByPedidoId(pedidoId)) {
            throw new ConflitoException("Já existe uma entrega cadastrada para o pedido " + pedidoId + ".");
        }

        if (pedido.status() != StatusPedido.PRONTO_PARA_ENVIO) {
            throw new ConflitoException("Não é possível criar entrega para pedido com status " + pedido.status()
                    + ". O pedido precisa estar em " + StatusPedido.PRONTO_PARA_ENVIO + ".");
        }

        String nomeEntregador = null;
        String observacoes = null;
        if (request != null) {
            nomeEntregador = normalizarTextoOpcional(request.nomeEntregador());
            observacoes = normalizarTextoOpcional(request.observacoes());
        }

        Entrega entrega = new Entrega(pedidoId, nomeEntregador, observacoes);
        try {
            Entrega salva = entregaRepository.saveAndFlush(entrega);
            return paraResponse(salva);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflitoException("Já existe uma entrega cadastrada para o pedido " + pedidoId + ".");
        }
    }

    @Transactional(readOnly = true)
    public EntregaResponse buscarPorId(Long entregaId) {
        validarId(entregaId, "entregaId");

        Optional<Entrega> entrega = entregaRepository.findById(entregaId);
        if (entrega.isEmpty()) {
            throw new RecursoNaoEncontradoException("Entrega com id " + entregaId + " não encontrada.");
        }
        return paraResponse(entrega.get());
    }

    @Transactional
    public EntregaResponse atualizarStatus(Long entregaId, StatusEntrega novoStatus) {
        validarId(entregaId, "entregaId");
        if (novoStatus == null) {
            throw new DadosInvalidosException("status é obrigatório.");
        }

        Optional<Entrega> entregaOptional = entregaRepository.buscarParaAtualizacao(entregaId);
        if (entregaOptional.isEmpty()) {
            throw new RecursoNaoEncontradoException("Entrega com id " + entregaId + " não encontrada.");
        }

        Entrega entrega = entregaOptional.get();
        entrega.atualizarStatus(novoStatus, LocalDateTime.now());
        entregaRepository.save(entrega);

        sincronizarPedido(entrega.getPedidoId(), novoStatus);

        return paraResponse(entrega);
    }

    private void sincronizarPedido(Long pedidoId, StatusEntrega novoStatus) {
        if (novoStatus == StatusEntrega.EM_ROTA) {
            sincronizacaoPedido.marcarEmEntrega(pedidoId);
        } else if (novoStatus == StatusEntrega.ENTREGUE) {
            sincronizacaoPedido.marcarEntregue(pedidoId);
        }
    }

    private void validarId(Long id, String campo) {
        if (id == null || id <= 0) {
            throw new DadosInvalidosException(campo + " deve ser um número inteiro positivo.");
        }
    }

    private String normalizarTextoOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        if (limpo.isEmpty()) {
            return null;
        }
        return limpo;
    }

    private EntregaResponse paraResponse(Entrega entrega) {
        return new EntregaResponse(
                entrega.getId(),
                entrega.getPedidoId(),
                entrega.getStatus(),
                entrega.getNomeEntregador(),
                entrega.getObservacoes(),
                entrega.getDataCriacao(),
                entrega.getDataSaida(),
                entrega.getDataEntrega()
        );
    }
}