package br.com.burgerexpress.entrega.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.burgerexpress.entrega.repository.EntregaRepository;
import br.com.burgerexpress.pedido.entity.Pedido;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.repository.PedidoRepository;
import br.com.burgerexpress.pedido.service.PedidoConsulta;
import br.com.burgerexpress.pedido.service.PedidoWorkflowService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.jdbc.core.JdbcTemplate;
@SpringBootTest
@AutoConfigureMockMvc
class EntregaControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private EntregaRepository entregaRepository;

    @Autowired
    private PedidoWorkflowService pedidoWorkflowService;

    @Autowired
    private PedidoConsulta pedidoConsulta;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void limparBase() {
        entregaRepository.deleteAll();
        jdbcTemplate.execute("DELETE FROM itens_pedido");
        pedidoRepository.deleteAll();
    }

    @Test
    void deveRetornar409AoCriarEntregaParaPedidoEmPreparacao() throws Exception {
        Long pedidoId = criarPedidoNoStatus(StatusPedido.EM_PREPARACAO);

        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/entregas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeEntregador\":\"João\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void deveExecutarFluxoCompletoDeEntregaESincronizarPedido() throws Exception {
        Long pedidoId = criarPedidoNoStatus(StatusPedido.PRONTO_PARA_ENVIO);


        MvcResult criacao = mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/entregas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeEntregador\":\"Lucas Motoboy\",\"observacoes\":\"Tocar interfone\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.pedidoId").value(pedidoId))
                .andExpect(jsonPath("$.status").value("AGUARDANDO_COLETA"))
                .andReturn();

        JsonNode jsonCriado = objectMapper.readTree(criacao.getResponse().getContentAsString());
        Long entregaId = jsonCriado.get("id").asLong();


        mockMvc.perform(get("/api/v1/entregas/" + entregaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(entregaId))
                .andExpect(jsonPath("$.status").value("AGUARDANDO_COLETA"));


        mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/entregas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomeEntregador\":\"Duplicado\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));


        mockMvc.perform(patch("/api/v1/entregas/" + entregaId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ENTREGUE\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));


        mockMvc.perform(patch("/api/v1/entregas/" + entregaId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"EM_ROTA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ROTA"))
                .andExpect(jsonPath("$.dataSaida").isNotEmpty());

        assertEquals(StatusPedido.EM_ENTREGA, pedidoConsulta.buscarPorId(pedidoId).status());


        mockMvc.perform(patch("/api/v1/entregas/" + entregaId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ENTREGUE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTREGUE"))
                .andExpect(jsonPath("$.dataEntrega").isNotEmpty());

        assertEquals(StatusPedido.ENTREGUE, pedidoConsulta.buscarPorId(pedidoId).status());


        mockMvc.perform(patch("/api/v1/entregas/" + entregaId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"EM_ROTA\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void deveRetornar404ParaPedidoOuEntregaInexistente() throws Exception {
        mockMvc.perform(post("/api/v1/pedidos/999999/entregas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/v1/entregas/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(patch("/api/v1/entregas/999999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"EM_ROTA\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deveRetornar400QuandoStatusEstiverAusente() throws Exception {
        Long pedidoId = criarPedidoNoStatus(StatusPedido.PRONTO_PARA_ENVIO);

        MvcResult criacao = mockMvc.perform(post("/api/v1/pedidos/" + pedidoId + "/entregas"))
                .andExpect(status().isCreated())
                .andReturn();
        Long entregaId = objectMapper.readTree(criacao.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(patch("/api/v1/entregas/" + entregaId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    private Long criarPedidoNoStatus(StatusPedido statusDesejado) {
        Pedido pedido = new Pedido(1L, 1L, "Sem cebola");
        pedido.adicionarItem(1L, 1, new BigDecimal("35.00"));
        Pedido salvo = pedidoRepository.saveAndFlush(pedido);
        Long pedidoId = salvo.getId();

        if (statusDesejado == StatusPedido.AGUARDANDO_PAGAMENTO) {
            return pedidoId;
        }
        pedidoWorkflowService.confirmarPagamento(pedidoId);
        if (statusDesejado == StatusPedido.CONFIRMADO) {
            return pedidoId;
        }
        pedidoWorkflowService.avancarStatus(pedidoId, StatusPedido.EM_PREPARACAO);
        if (statusDesejado == StatusPedido.EM_PREPARACAO) {
            return pedidoId;
        }
        pedidoWorkflowService.avancarStatus(pedidoId, StatusPedido.PRONTO_PARA_ENVIO);
        return pedidoId;
    }
}
