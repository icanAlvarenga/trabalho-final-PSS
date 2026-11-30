package br.com.burgerexpress.entrega.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.burgerexpress.entrega.dto.CriarEntregaRequest;
import br.com.burgerexpress.entrega.dto.EntregaResponse;
import br.com.burgerexpress.entrega.entity.Entrega;
import br.com.burgerexpress.entrega.entity.StatusEntrega;
import br.com.burgerexpress.entrega.exception.TransicaoEntregaInvalidaException;
import br.com.burgerexpress.entrega.repository.EntregaRepository;
import br.com.burgerexpress.pedido.dto.PedidoResponse;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.service.PedidoConsulta;
import br.com.burgerexpress.shared.exception.ConflitoException;
import br.com.burgerexpress.shared.exception.DadosInvalidosException;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EntregaServiceTest {

    private EntregaRepository entregaRepository;
    private PedidoConsulta pedidoConsulta;
    private SincronizacaoPedidoEntrega sincronizacaoPedido;
    private EntregaService entregaService;

    @BeforeEach
    void setUp() {
        entregaRepository = mock(EntregaRepository.class);
        pedidoConsulta = mock(PedidoConsulta.class);
        sincronizacaoPedido = mock(SincronizacaoPedidoEntrega.class);
        entregaService = new EntregaService(entregaRepository, pedidoConsulta, sincronizacaoPedido);
    }

    @Test
    void deveCriarEntregaQuandoPedidoEstiverProntoParaEnvio() {
        when(pedidoConsulta.buscarPorId(10L)).thenReturn(pedidoComStatus(10L, StatusPedido.PRONTO_PARA_ENVIO));
        when(entregaRepository.existsByPedidoId(10L)).thenReturn(false);

        Entrega persistida = new Entrega(10L, "Carlos Silva", "Portão azul");
        ReflectionTestUtils.setField(persistida, "id", 1L);
        when(entregaRepository.saveAndFlush(any(Entrega.class))).thenReturn(persistida);

        EntregaResponse resposta = entregaService.criarEntrega(
                10L, new CriarEntregaRequest("  Carlos Silva  ", "  Portão azul  "));

        assertEquals(1L, resposta.id());
        assertEquals(10L, resposta.pedidoId());
        assertEquals(StatusEntrega.AGUARDANDO_COLETA, resposta.status());
        assertEquals("Carlos Silva", resposta.nomeEntregador());
        assertEquals("Portão azul", resposta.observacoes());
        assertNotNull(resposta.dataCriacao());
        assertNull(resposta.dataSaida());
        assertNull(resposta.dataEntrega());
    }

    @Test
    void deveRecusarCriacaoParaPedidoQueNaoEstaProntoParaEnvio() {
        StatusPedido[] statusBloqueados = new StatusPedido[] {
                StatusPedido.AGUARDANDO_PAGAMENTO,
                StatusPedido.CONFIRMADO,
                StatusPedido.EM_PREPARACAO,
                StatusPedido.CANCELADO
        };

        for (int i = 0; i < statusBloqueados.length; i++) {
            StatusPedido statusAtual = statusBloqueados[i];
            Long pedidoId = Long.valueOf(20L + i);
            when(pedidoConsulta.buscarPorId(pedidoId)).thenReturn(pedidoComStatus(pedidoId, statusAtual));
            when(entregaRepository.existsByPedidoId(pedidoId)).thenReturn(false);

            try {
                entregaService.criarEntrega(pedidoId, null);
                fail("Deveria lançar ConflitoException para status " + statusAtual);
            } catch (ConflitoException ex) {
                assertEquals(409, ex.getStatus().value());
            }
        }
        verify(entregaRepository, never()).saveAndFlush(any(Entrega.class));
    }

    @Test
    void deveRecusarSegundaEntregaParaOMesmoPedido() {
        when(pedidoConsulta.buscarPorId(10L)).thenReturn(pedidoComStatus(10L, StatusPedido.PRONTO_PARA_ENVIO));
        when(entregaRepository.existsByPedidoId(10L)).thenReturn(true);

        try {
            entregaService.criarEntrega(10L, null);
            fail("Deveria lançar ConflitoException para entrega duplicada");
        } catch (ConflitoException ex) {
            assertEquals(409, ex.getStatus().value());
        }
        verify(entregaRepository, never()).saveAndFlush(any(Entrega.class));
    }

    @Test
    void devePropagarNotFoundQuandoPedidoNaoExistir() {
        when(pedidoConsulta.buscarPorId(99L))
                .thenThrow(new RecursoNaoEncontradoException("Pedido com id 99 não encontrado."));

        try {
            entregaService.criarEntrega(99L, null);
            fail("Deveria lançar RecursoNaoEncontradoException");
        } catch (RecursoNaoEncontradoException ex) {
            assertEquals(404, ex.getStatus().value());
        }
    }

    @Test
    void deveAtualizarParaEmRotaESincronizarPedido() {
        Entrega entrega = new Entrega(10L, "Carlos", null);
        ReflectionTestUtils.setField(entrega, "id", 5L);
        when(entregaRepository.buscarParaAtualizacao(5L)).thenReturn(Optional.of(entrega));
        when(entregaRepository.save(entrega)).thenReturn(entrega);

        EntregaResponse resposta = entregaService.atualizarStatus(5L, StatusEntrega.EM_ROTA);

        assertEquals(StatusEntrega.EM_ROTA, resposta.status());
        assertNotNull(resposta.dataSaida());
        assertNull(resposta.dataEntrega());
        verify(sincronizacaoPedido).marcarEmEntrega(10L);
        verify(sincronizacaoPedido, never()).marcarEntregue(10L);
    }

    @Test
    void deveAtualizarParaEntregueESincronizarPedido() {
        Entrega entrega = new Entrega(10L, "Carlos", null);
        ReflectionTestUtils.setField(entrega, "id", 5L);
        entrega.atualizarStatus(StatusEntrega.EM_ROTA, LocalDateTime.now());
        when(entregaRepository.buscarParaAtualizacao(5L)).thenReturn(Optional.of(entrega));
        when(entregaRepository.save(entrega)).thenReturn(entrega);

        EntregaResponse resposta = entregaService.atualizarStatus(5L, StatusEntrega.ENTREGUE);

        assertEquals(StatusEntrega.ENTREGUE, resposta.status());
        assertNotNull(resposta.dataEntrega());
        verify(sincronizacaoPedido).marcarEntregue(10L);
    }

    @Test
    void deveRecusarPuloDeAguardandoColetaParaEntregue() {
        Entrega entrega = new Entrega(10L, "Carlos", null);
        ReflectionTestUtils.setField(entrega, "id", 5L);
        when(entregaRepository.buscarParaAtualizacao(5L)).thenReturn(Optional.of(entrega));

        try {
            entregaService.atualizarStatus(5L, StatusEntrega.ENTREGUE);
            fail("Deveria lançar TransicaoEntregaInvalidaException");
        } catch (TransicaoEntregaInvalidaException ex) {
            assertEquals(409, ex.getStatus().value());
        }
        verify(entregaRepository, never()).save(any(Entrega.class));
        verify(sincronizacaoPedido, never()).marcarEntregue(10L);
    }

    @Test
    void deveRecusarAtualizacaoDeEntregaInexistente() {
        when(entregaRepository.buscarParaAtualizacao(404L)).thenReturn(Optional.empty());

        try {
            entregaService.atualizarStatus(404L, StatusEntrega.EM_ROTA);
            fail("Deveria lançar RecursoNaoEncontradoException");
        } catch (RecursoNaoEncontradoException ex) {
            assertEquals(404, ex.getStatus().value());
        }
    }

    @Test
    void deveRecusarStatusNuloNaAtualizacao() {
        try {
            entregaService.atualizarStatus(5L, null);
            fail("Deveria lançar DadosInvalidosException");
        } catch (DadosInvalidosException ex) {
            assertEquals(400, ex.getStatus().value());
        }
    }

    private PedidoResponse pedidoComStatus(Long pedidoId, StatusPedido status) {
        return new PedidoResponse(
                pedidoId,
                1L,
                1L,
                Instant.now(),
                status,
                null,
                new BigDecimal("49.90"),
                Collections.emptyList()
        );
    }
}