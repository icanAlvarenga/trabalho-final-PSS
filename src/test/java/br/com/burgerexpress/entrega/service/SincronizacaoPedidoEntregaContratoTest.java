package br.com.burgerexpress.entrega.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import br.com.burgerexpress.entrega.dto.EntregaResponse;
import br.com.burgerexpress.entrega.entity.Entrega;
import br.com.burgerexpress.entrega.entity.StatusEntrega;
import br.com.burgerexpress.entrega.repository.EntregaRepository;
import br.com.burgerexpress.pedido.dto.PedidoResponse;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.service.PedidoConsulta;
import br.com.burgerexpress.pedido.service.PedidoWorkflowService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class SincronizacaoPedidoEntregaContratoTest {

    @Test
    void deveExecutarCicloComImplementacaoEmMemoriaSubstituivel() {
        PedidosEmMemoriaFake fakePedidos = new PedidosEmMemoriaFake();
        fakePedidos.registrarPedido(100L, StatusPedido.PRONTO_PARA_ENVIO);

        EntregaRepository repository = mock(EntregaRepository.class);
        Entrega entrega = new Entrega(100L, "Ana", null);
        ReflectionTestUtils.setField(entrega, "id", 1L);

        when(repository.existsByPedidoId(100L)).thenReturn(false);
        when(repository.saveAndFlush(any(Entrega.class))).thenReturn(entrega);
        when(repository.buscarParaAtualizacao(1L)).thenReturn(Optional.of(entrega));
        when(repository.save(entrega)).thenReturn(entrega);

        EntregaService service = new EntregaService(repository, fakePedidos, fakePedidos);

        EntregaResponse criada = service.criarEntrega(100L, null);
        assertEquals(StatusEntrega.AGUARDANDO_COLETA, criada.status());

        service.atualizarStatus(1L, StatusEntrega.EM_ROTA);
        assertEquals(StatusPedido.EM_ENTREGA, fakePedidos.buscarPorId(100L).status());

        service.atualizarStatus(1L, StatusEntrega.ENTREGUE);
        assertEquals(StatusPedido.ENTREGUE, fakePedidos.buscarPorId(100L).status());
    }

    @Test
    void adaptadorDeveDelegarParaPedidoWorkflowService() {
        PedidoWorkflowService workflow = mock(PedidoWorkflowService.class);
        SincronizacaoPedidoEntrega adaptador = new SincronizacaoPedidoWorkflowAdapter(workflow);

        adaptador.marcarEmEntrega(77L);
        adaptador.marcarEntregue(77L);

        verify(workflow).marcarEmEntrega(77L);
        verify(workflow).marcarEntregue(77L);
    }

    private static final class PedidosEmMemoriaFake implements PedidoConsulta, SincronizacaoPedidoEntrega {

        private final Map<Long, StatusPedido> statusPorPedido = new HashMap<>();

        void registrarPedido(Long pedidoId, StatusPedido status) {
            statusPorPedido.put(pedidoId, status);
        }

        @Override
        public PedidoResponse buscarPorId(Long pedidoId) {
            return new PedidoResponse(
                    pedidoId,
                    1L,
                    1L,
                    Instant.now(),
                    statusPorPedido.get(pedidoId),
                    null,
                    BigDecimal.TEN,
                    Collections.emptyList()
            );
        }

        @Override
        public List<PedidoResponse> listarPorCliente(Long clienteId) {
            return Collections.emptyList();
        }

        @Override
        public void marcarEmEntrega(Long pedidoId) {
            statusPorPedido.put(pedidoId, StatusPedido.EM_ENTREGA);
        }

        @Override
        public void marcarEntregue(Long pedidoId) {
            statusPorPedido.put(pedidoId, StatusPedido.ENTREGUE);
        }
    }
}