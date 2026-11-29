package br.com.burgerexpress.pagamento.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.repository.PedidoRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

/**
 * Fluxo completo com banco H2 e o PedidoWorkflowService real: prova que pagamento aprovado confirma o pedido
 * pelo contrato do módulo de pedidos e que as regras de erro retornam o HTTP correto. Cada teste é revertido.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PagamentoControllerIntegracaoTest {

    private static final String PIX_APROVADO = "{\"metodo\":\"PIX\",\"resultadoSimulado\":\"APROVADO\"}";
    private static final String PIX_RECUSADO = "{\"metodo\":\"PIX\",\"resultadoSimulado\":\"RECUSADO\"}";
    private static final String CARTAO_APROVADO = "{\"metodo\":\"CARTAO\",\"resultadoSimulado\":\"APROVADO\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PedidoRepository pedidoRepository;

    private Pedido criarPedido() {
        Pedido pedido = new Pedido(1L, 2L, null);
        pedido.adicionarItem(5L, 2, new BigDecimal("10.00"));
        return pedidoRepository.saveAndFlush(pedido);
    }

    private MvcResult pagar(Long pedidoId, String corpo) throws Exception {
        return mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo)).andReturn();
    }

    private StatusPedido statusDoPedido(Long pedidoId) {
        return pedidoRepository.findById(pedidoId).get().getStatus();
    }

    @Test
    void pagamentoAprovadoRetorna201EConfirmaOPedido() throws Exception {
        Long pedidoId = criarPedido().getId();

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PIX_APROVADO))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("APROVADO"))
                .andExpect(jsonPath("$.metodo").value("PIX"))
                .andExpect(jsonPath("$.pedidoId").value(pedidoId))
                .andExpect(jsonPath("$.valor").value(20.0))
                .andExpect(jsonPath("$.aviso").exists());

        assertEquals(StatusPedido.CONFIRMADO, statusDoPedido(pedidoId));
    }

    @Test
    void pagamentoRecusadoRetorna201EMantemOPedidoAguardando() throws Exception {
        Long pedidoId = criarPedido().getId();

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PIX_RECUSADO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("RECUSADO"));

        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, statusDoPedido(pedidoId));
    }

    @Test
    void depoisDeRecusadoUmNovoPagamentoAprovadoConfirmaOPedido() throws Exception {
        Long pedidoId = criarPedido().getId();
        pagar(pedidoId, PIX_RECUSADO);

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CARTAO_APROVADO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APROVADO"))
                .andExpect(jsonPath("$.metodo").value("CARTAO"));

        assertEquals(StatusPedido.CONFIRMADO, statusDoPedido(pedidoId));
    }

    @Test
    void segundoPagamentoAprovadoRetorna409() throws Exception {
        Long pedidoId = criarPedido().getId();
        pagar(pedidoId, PIX_APROVADO);

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CARTAO_APROVADO))
                .andExpect(status().isConflict());
    }

    @Test
    void pedidoInexistenteRetorna404() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos/999999/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PIX_APROVADO))
                .andExpect(status().isNotFound());
    }

    @Test
    void pedidoCanceladoRetorna409() throws Exception {
        Pedido pedido = criarPedido();
        pedido.alterarStatus(StatusPedido.CANCELADO);
        pedidoRepository.saveAndFlush(pedido);

        mockMvc.perform(post("/api/v1/pedidos/" + pedido.getId() + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PIX_APROVADO))
                .andExpect(status().isConflict());
    }

    @Test
    void pedidoForaDeAguardandoPagamentoRetorna409() throws Exception {
        Pedido pedido = criarPedido();
        pedido.alterarStatus(StatusPedido.EM_PREPARACAO);
        pedidoRepository.saveAndFlush(pedido);

        mockMvc.perform(post("/api/v1/pedidos/" + pedido.getId() + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PIX_RECUSADO))
                .andExpect(status().isConflict());
    }

    @Test
    void camposObrigatoriosAusentesRetorna400() throws Exception {
        Long pedidoId = criarPedido().getId();

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        assertEquals(StatusPedido.AGUARDANDO_PAGAMENTO, statusDoPedido(pedidoId));
    }

    @Test
    void metodoInvalidoRetorna400() throws Exception {
        Long pedidoId = criarPedido().getId();

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metodo\":\"BOLETO\",\"resultadoSimulado\":\"APROVADO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void jsonMalformadoRetorna400() throws Exception {
        Long pedidoId = criarPedido().getId();

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{metodo:"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dadosDeCartaoEnviadosSaoIgnoradosENaoAparecemNaResposta() throws Exception {
        Long pedidoId = criarPedido().getId();
        String corpoComDadosExtras = "{\"metodo\":\"CARTAO\",\"resultadoSimulado\":\"APROVADO\","
                + "\"numeroCartao\":\"4111111111111111\",\"cvv\":\"123\"}";

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/pagamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoComDadosExtras))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroCartao").doesNotExist())
                .andExpect(jsonPath("$.cvv").doesNotExist());
    }

    @Test
    void consultaPagamentoCriadoRetorna200() throws Exception {
        Long pedidoId = criarPedido().getId();
        MvcResult criado = pagar(pedidoId, PIX_APROVADO);
        String localizacao = criado.getResponse().getHeader("Location");

        mockMvc.perform(get(localizacao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pedidoId").value(pedidoId))
                .andExpect(jsonPath("$.status").value("APROVADO"));
    }

    @Test
    void consultaPagamentoInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/api/v1/pagamentos/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void idNaoNumericoNaConsultaRetorna400() throws Exception {
        mockMvc.perform(get("/api/v1/pagamentos/abc"))
                .andExpect(status().isBadRequest());
    }
}
