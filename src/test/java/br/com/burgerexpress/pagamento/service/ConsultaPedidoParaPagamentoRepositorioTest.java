package br.com.burgerexpress.pagamento.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.when;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.repository.PedidoRepository;
import br.com.burgerexpress.shared.exception.RecursoNaoEncontradoException;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConsultaPedidoParaPagamentoRepositorioTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Test
    void devolveStatusETotalDoPedido() {
        Pedido pedido = new Pedido(1L, 2L, null);
        pedido.adicionarItem(5L, 2, new BigDecimal("10.00"));
        when(pedidoRepository.findById(7L)).thenReturn(Optional.of(pedido));
        ConsultaPedidoParaPagamento consulta = new ConsultaPedidoParaPagamentoRepositorio(pedidoRepository);

        DadosPedidoPagamento dados = consulta.buscar(7L);

        assertEquals(7L, dados.id());
        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, dados.status());
        assertEquals(0, new BigDecimal("20.00").compareTo(dados.total()));
    }

    @Test
    void pedidoInexistenteGeraNaoEncontrado() {
        when(pedidoRepository.findById(99L)).thenReturn(Optional.empty());
        ConsultaPedidoParaPagamento consulta = new ConsultaPedidoParaPagamentoRepositorio(pedidoRepository);

        try {
            consulta.buscar(99L);
            fail("Era esperado RecursoNaoEncontradoException.");
        } catch (RecursoNaoEncontradoException esperado) {
            // comportamento esperado (404)
        }
    }
}
