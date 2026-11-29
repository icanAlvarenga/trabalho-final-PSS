package br.com.burgerexpress.pagamento.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import br.com.burgerexpress.pagamento.dto.PagamentoRequest;
import br.com.burgerexpress.pagamento.dto.PagamentoResponse;
import br.com.burgerexpress.pagamento.dto.ResultadoSimulado;
import br.com.burgerexpress.pagamento.entity.MetodoPagamento;
import br.com.burgerexpress.pagamento.entity.Pagamento;
import br.com.burgerexpress.pagamento.entity.StatusPagamento;
import br.com.burgerexpress.pagamento.repository.PagamentoRepository;
import br.com.burgerexpress.pagamento.service.estrategia.CartaoPagamentoStrategy;
import br.com.burgerexpress.pagamento.service.estrategia.PixPagamentoStrategy;
import br.com.burgerexpress.pagamento.service.estrategia.RegistroEstrategiasPagamento;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.shared.exception.ConflitoException;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PagamentoServiceTest {

    private static final BigDecimal TOTAL = new BigDecimal("59.90");

    @Mock
    private PagamentoRepository pagamentoRepository;

    @Mock
    private ConsultaPedidoParaPagamento consultaPedido;

    @Mock
    private ConfirmacaoPagamentoPedido confirmacaoPedido;

    private PagamentoService service;

    @BeforeEach
    void montarServico() {
        RegistroEstrategiasPagamento registro = new RegistroEstrategiasPagamento(
                List.of(new PixPagamentoStrategy(), new CartaoPagamentoStrategy()));
        service = new PagamentoService(pagamentoRepository, consultaPedido, confirmacaoPedido, registro,
                new PagamentoMapperImpl());
    }

    private DadosPedidoPagamento pedido(StatusPedido status) {
        return new DadosPedidoPagamento(1L, status, TOTAL);
    }

    private Pagamento salvo(MetodoPagamento metodo, StatusPagamento status) {
        return new Pagamento(1L, metodo, status, TOTAL, "SIM-X");
    }

    private Pagamento capturarPagamentoSalvo() {
        ArgumentCaptor<Pagamento> captor = ArgumentCaptor.forClass(Pagamento.class);
        verify(pagamentoRepository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    void pagamentoAprovadoConfirmaOPedido() {
        when(consultaPedido.buscar(1L)).thenReturn(pedido(StatusPedido.AGUARDANDO_PAGAMENTO));
        when(pagamentoRepository.save(any(Pagamento.class))).thenReturn(salvo(MetodoPagamento.PIX, StatusPagamento.APROVADO));

        PagamentoResponse resposta = service.processarPagamento(1L,
                new PagamentoRequest(MetodoPagamento.PIX, ResultadoSimulado.APROVADO));

        verify(confirmacaoPedido).confirmar(1L);
        Pagamento gravado = capturarPagamentoSalvo();
        assertEquals(StatusPagamento.APROVADO, gravado.getStatus());
        assertEquals(1L, gravado.getPedidoId());
        assertEquals(MetodoPagamento.PIX, gravado.getMetodo());
        assertEquals(0, TOTAL.compareTo(gravado.getValor()));
        assertTrue(gravado.getReferenciaSimulada().startsWith("PIX-SIM-"));
        assertEquals(StatusPagamento.APROVADO, resposta.status());
    }

    @Test
    void pagamentoRecusadoEhRegistradoEnaoConfirmaOPedido() {
        when(consultaPedido.buscar(1L)).thenReturn(pedido(StatusPedido.AGUARDANDO_PAGAMENTO));
        when(pagamentoRepository.save(any(Pagamento.class))).thenReturn(salvo(MetodoPagamento.PIX, StatusPagamento.RECUSADO));

        PagamentoResponse resposta = service.processarPagamento(1L,
                new PagamentoRequest(MetodoPagamento.PIX, ResultadoSimulado.RECUSADO));

        verify(confirmacaoPedido, never()).confirmar(any());
        assertEquals(StatusPagamento.RECUSADO, capturarPagamentoSalvo().getStatus());
        assertEquals(StatusPagamento.RECUSADO, resposta.status());
    }

    @Test
    void metodoCartaoUsaAEstrategiaDeCartao() {
        when(consultaPedido.buscar(1L)).thenReturn(pedido(StatusPedido.AGUARDANDO_PAGAMENTO));
        when(pagamentoRepository.save(any(Pagamento.class))).thenReturn(salvo(MetodoPagamento.CARTAO, StatusPagamento.APROVADO));

        service.processarPagamento(1L, new PagamentoRequest(MetodoPagamento.CARTAO, ResultadoSimulado.APROVADO));

        Pagamento gravado = capturarPagamentoSalvo();
        assertEquals(MetodoPagamento.CARTAO, gravado.getMetodo());
        assertTrue(gravado.getReferenciaSimulada().startsWith("CARTAO-SIM-"));
    }

    @Test
    void pedidoInexistenteGeraNaoEncontradoESemEfeitos() {
        when(consultaPedido.buscar(99L)).thenThrow(new RecursoNaoEncontradoException("Pedido com id 99 não encontrado."));

        try {
            service.processarPagamento(99L, new PagamentoRequest(MetodoPagamento.PIX, ResultadoSimulado.APROVADO));
            fail("Era esperado RecursoNaoEncontradoException.");
        } catch (RecursoNaoEncontradoException esperado) {
            // comportamento esperado
        }

        verifyNoInteractions(pagamentoRepository, confirmacaoPedido);
    }

    @Test
    void pagamentoAprovadoDuplicadoGeraConflitoESemEfeitos() {
        when(consultaPedido.buscar(1L)).thenReturn(pedido(StatusPedido.CONFIRMADO));
        when(pagamentoRepository.existsByPedidoIdAndStatus(1L, StatusPagamento.APROVADO)).thenReturn(true);

        try {
            service.processarPagamento(1L, new PagamentoRequest(MetodoPagamento.PIX, ResultadoSimulado.APROVADO));
            fail("Era esperado PagamentoDuplicadoException.");
        } catch (PagamentoDuplicadoException esperado) {
            // comportamento esperado (409)
        }

        verify(pagamentoRepository, never()).save(any(Pagamento.class));
        verifyNoInteractions(confirmacaoPedido);
    }

    @Test
    void pedidoJaConfirmadoNaoAceitaNovoPagamento() {
        when(consultaPedido.buscar(1L)).thenReturn(pedido(StatusPedido.CONFIRMADO));

        try {
            service.processarPagamento(1L, new PagamentoRequest(MetodoPagamento.PIX, ResultadoSimulado.RECUSADO));
            fail("Era esperado ConflitoException.");
        } catch (ConflitoException esperado) {
            assertFalse(esperado instanceof PagamentoDuplicadoException);
        }

        verify(pagamentoRepository, never()).save(any(Pagamento.class));
        verifyNoInteractions(confirmacaoPedido);
    }

    @Test
    void pedidoCanceladoNaoAceitaPagamento() {
        when(consultaPedido.buscar(1L)).thenReturn(pedido(StatusPedido.CANCELADO));

        try {
            service.processarPagamento(1L, new PagamentoRequest(MetodoPagamento.CARTAO, ResultadoSimulado.APROVADO));
            fail("Era esperado ConflitoException.");
        } catch (ConflitoException esperado) {
            // comportamento esperado (409)
        }

        verify(pagamentoRepository, never()).save(any(Pagamento.class));
        verifyNoInteractions(confirmacaoPedido);
    }

    @Test
    void consultaPagamentoExistente() {
        when(pagamentoRepository.findById(5L)).thenReturn(Optional.of(salvo(MetodoPagamento.PIX, StatusPagamento.APROVADO)));

        PagamentoResponse resposta = service.consultarPagamento(5L);

        assertEquals(StatusPagamento.APROVADO, resposta.status());
        assertEquals(1L, resposta.pedidoId());
    }

    @Test
    void consultaPagamentoInexistenteGeraNaoEncontrado() {
        when(pagamentoRepository.findById(5L)).thenReturn(Optional.empty());

        try {
            service.consultarPagamento(5L);
            fail("Era esperado RecursoNaoEncontradoException.");
        } catch (RecursoNaoEncontradoException esperado) {
            // comportamento esperado (404)
        }
    }
}
