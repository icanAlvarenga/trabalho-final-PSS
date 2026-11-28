package br.com.burgerexpress.pedido.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import br.com.burgerexpress.pedido.dto.PedidoResponse;
import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.repository.PedidoRepository;
import br.com.burgerexpress.pedido.service.estado.EstadosParaTeste;
import br.com.burgerexpress.pedido.service.estado.TransicaoInvalidaException;
import br.com.burgerexpress.shared.exception.DadosInvalidosException;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

/** Testa o PedidoWorkflowService com os estados reais e as dependências externas simuladas. */
@ExtendWith(MockitoExtension.class)
class PedidoWorkflowServiceTest {

    private static final Long ID = 1L;

    @Mock
    private PedidoRepository pedidoRepository;
    @Mock
    private DevolucaoEstoquePedido devolucaoEstoque;
    @Mock
    private PedidoConsulta pedidoConsulta;

    private PedidoWorkflowService service;

    @BeforeEach
    void criarServico() {
        service = new PedidoWorkflowService(pedidoRepository, EstadosParaTeste.resolver(), devolucaoEstoque,
                pedidoConsulta);
    }

    private Pedido pedidoComStatus(StatusPedido status) {
        Pedido pedido = EstadosParaTeste.pedidoComStatus(status);
        pedido.adicionarItem(10L, 2, new BigDecimal("10.00"));
        pedido.adicionarItem(11L, 1, new BigDecimal("5.00"));
        return pedido;
    }

    private void pedidoEncontrado(Pedido pedido) {
        when(pedidoRepository.buscarParaAtualizacao(ID)).thenReturn(Optional.of(pedido));
    }

    private PedidoResponse resposta(StatusPedido status) {
        return new PedidoResponse(ID, 1L, 1L, Instant.now(), status, null, new BigDecimal("25.00"), List.of());
    }

    // ---------- fluxo válido ----------

    @Test
    void percorreOFluxoCompletoAteEntregue() {
        Pedido pedido = pedidoComStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedidoEncontrado(pedido);
        PedidoResponse respostaDoPreparo = resposta(StatusPedido.EM_PREPARACAO);
        PedidoResponse respostaDoPronto = resposta(StatusPedido.PRONTO_PARA_ENVIO);
        when(pedidoConsulta.buscarPorId(ID)).thenReturn(respostaDoPreparo, respostaDoPronto);

        service.confirmarPagamento(ID);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);

        assertThat(service.avancarStatus(ID, StatusPedido.EM_PREPARACAO)).isSameAs(respostaDoPreparo);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_PREPARACAO);

        assertThat(service.avancarStatus(ID, StatusPedido.PRONTO_PARA_ENVIO)).isSameAs(respostaDoPronto);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.PRONTO_PARA_ENVIO);

        service.marcarEmEntrega(ID);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.EM_ENTREGA);

        service.marcarEntregue(ID);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.ENTREGUE);

        verify(pedidoRepository, times(5)).save(pedido);
        verifyNoInteractions(devolucaoEstoque);
    }

    // ---------- saltos inválidos ----------

    @Test
    void recusaSaltosDeStatusSemAlterarNemGravarOPedido() {
        Pedido pedido = pedidoComStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedidoEncontrado(pedido);

        recusaAvanco(pedido, StatusPedido.EM_PREPARACAO);
        recusaAvanco(pedido, StatusPedido.PRONTO_PARA_ENVIO);
        recusaAvanco(pedido, StatusPedido.EM_ENTREGA);
        recusaAvanco(pedido, StatusPedido.ENTREGUE);
        try {
            service.marcarEmEntrega(ID);
            fail("Deveria recusar marcarEmEntrega");
        } catch (TransicaoInvalidaException esperado) {
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.AGUARDANDO_PAGAMENTO);
        }
        try {
            service.marcarEntregue(ID);
            fail("Deveria recusar marcarEntregue");
        } catch (TransicaoInvalidaException esperado) {
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.AGUARDANDO_PAGAMENTO);
        }

        verify(pedidoRepository, never()).save(any(Pedido.class));
        verifyNoInteractions(pedidoConsulta);
    }

    @Test
    void avancoManualNaoLevaParaEmEntregaNemEntregue() {
        Pedido pronto = pedidoComStatus(StatusPedido.PRONTO_PARA_ENVIO);
        pedidoEncontrado(pronto);
        recusaAvanco(pronto, StatusPedido.EM_ENTREGA);
        recusaAvanco(pronto, StatusPedido.ENTREGUE);

        Pedido emEntrega = pedidoComStatus(StatusPedido.EM_ENTREGA);
        pedidoEncontrado(emEntrega);
        recusaAvanco(emEntrega, StatusPedido.ENTREGUE);

        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void confirmarPagamentoDuasVezesEhRecusado() {
        Pedido pedido = pedidoComStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedidoEncontrado(pedido);

        service.confirmarPagamento(ID);
        try {
            service.confirmarPagamento(ID);
            fail("Deveria recusar a segunda confirmação");
        } catch (TransicaoInvalidaException esperado) {
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CONFIRMADO);
        }
        verify(pedidoRepository, times(1)).save(pedido);
    }

    // ---------- cancelamento e devolução de estoque ----------

    @Test
    void cancelaPedidoAguardandoPagamentoEDevolveOEstoqueDeCadaItem() {
        Pedido pedido = pedidoComStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedidoEncontrado(pedido);
        PedidoResponse cancelado = resposta(StatusPedido.CANCELADO);
        when(pedidoConsulta.buscarPorId(ID)).thenReturn(cancelado);

        PedidoResponse resultado = service.cancelar(ID);

        assertThat(resultado).isSameAs(cancelado);
        assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
        verify(pedidoRepository).save(pedido);
        verify(devolucaoEstoque).devolverEstoque(10L, 2);
        verify(devolucaoEstoque).devolverEstoque(11L, 1);
        verifyNoMoreInteractions(devolucaoEstoque);
    }

    @Test
    void naoDevolveEstoqueDuasVezesQuandoCancelaOMesmoPedidoDeNovo() {
        Pedido pedido = pedidoComStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedidoEncontrado(pedido);
        when(pedidoConsulta.buscarPorId(ID)).thenReturn(resposta(StatusPedido.CANCELADO));

        service.cancelar(ID);
        try {
            service.cancelar(ID);
            fail("Deveria recusar o segundo cancelamento");
        } catch (TransicaoInvalidaException esperado) {
            assertThat(pedido.getStatus()).isEqualTo(StatusPedido.CANCELADO);
        }

        verify(devolucaoEstoque, times(1)).devolverEstoque(10L, 2);
        verify(devolucaoEstoque, times(1)).devolverEstoque(11L, 1);
        verifyNoMoreInteractions(devolucaoEstoque);
        verify(pedidoRepository, times(1)).save(pedido);
    }

    @Test
    void recusaCancelamentoDepoisDaConfirmacaoSemMexerNoEstoque() {
        for (StatusPedido status : StatusPedido.values()) {
            if (status == StatusPedido.AGUARDANDO_PAGAMENTO) {
                continue;
            }
            Pedido pedido = pedidoComStatus(status);
            pedidoEncontrado(pedido);
            try {
                service.cancelar(ID);
                fail("Deveria recusar o cancelamento em " + status);
            } catch (TransicaoInvalidaException esperado) {
                assertThat(pedido.getStatus()).as("status após recusa").isEqualTo(status);
            }
        }

        verifyNoInteractions(devolucaoEstoque);
        verify(pedidoRepository, never()).save(any(Pedido.class));
    }

    @Test
    void propagaAFalhaDaDevolucaoDeEstoqueParaQueATransacaoSejaDesfeita() {
        Pedido pedido = pedidoComStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedidoEncontrado(pedido);
        doThrow(new RecursoNaoEncontradoException("Produto não encontrado com id: 10"))
                .when(devolucaoEstoque).devolverEstoque(10L, 2);

        try {
            service.cancelar(ID);
            fail("Deveria propagar a falha da devolução");
        } catch (RecursoNaoEncontradoException esperado) {
            assertThat(esperado.getMessage()).contains("10");
        }
        verify(pedidoConsulta, never()).buscarPorId(any(Long.class));
    }

    // ---------- entradas inválidas e pedido inexistente ----------

    @Test
    void lancaNaoEncontradoQuandoOPedidoNaoExiste() {
        when(pedidoRepository.buscarParaAtualizacao(99L)).thenReturn(Optional.empty());

        try {
            service.confirmarPagamento(99L);
            fail("Deveria lançar RecursoNaoEncontradoException");
        } catch (RecursoNaoEncontradoException esperado) {
            assertThat(esperado.getMessage()).contains("99");
        }
        try {
            service.avancarStatus(99L, StatusPedido.EM_PREPARACAO);
            fail("Deveria lançar RecursoNaoEncontradoException");
        } catch (RecursoNaoEncontradoException esperado) {
            assertThat(esperado.getMessage()).contains("99");
        }
        try {
            service.marcarEmEntrega(99L);
            fail("Deveria lançar RecursoNaoEncontradoException");
        } catch (RecursoNaoEncontradoException esperado) {
            assertThat(esperado.getMessage()).contains("99");
        }
        try {
            service.marcarEntregue(99L);
            fail("Deveria lançar RecursoNaoEncontradoException");
        } catch (RecursoNaoEncontradoException esperado) {
            assertThat(esperado.getMessage()).contains("99");
        }
        try {
            service.cancelar(99L);
            fail("Deveria lançar RecursoNaoEncontradoException");
        } catch (RecursoNaoEncontradoException esperado) {
            assertThat(esperado.getMessage()).contains("99");
        }
        verifyNoInteractions(devolucaoEstoque);
    }

    @Test
    void rejeitaIdNuloOuNaoPositivoSemConsultarOBanco() {
        Long[] invalidos = {null, 0L, -1L};
        for (Long id : invalidos) {
            try {
                service.cancelar(id);
                fail("Deveria lançar DadosInvalidosException para " + id);
            } catch (DadosInvalidosException esperado) {
                assertThat(esperado.getMessage()).contains("pedidoId");
            }
        }
        verifyNoInteractions(pedidoRepository);
        verifyNoInteractions(devolucaoEstoque);
    }

    @Test
    void rejeitaStatusNuloNoAvancoManual() {
        try {
            service.avancarStatus(ID, null);
            fail("Deveria lançar DadosInvalidosException");
        } catch (DadosInvalidosException esperado) {
            assertThat(esperado.getMessage()).contains("status");
        }
        verifyNoInteractions(pedidoRepository);
    }

    private void recusaAvanco(Pedido pedido, StatusPedido destino) {
        StatusPedido original = pedido.getStatus();
        try {
            service.avancarStatus(ID, destino);
            fail("Deveria recusar " + original + " -> " + destino);
        } catch (TransicaoInvalidaException esperado) {
            assertThat(pedido.getStatus()).isEqualTo(original);
        }
    }
}
