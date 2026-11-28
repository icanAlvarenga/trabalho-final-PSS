package br.com.burgerexpress.pedido.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.com.burgerexpress.catalogo.entity.Categoria;
import br.com.burgerexpress.catalogo.entity.Produto;
import br.com.burgerexpress.catalogo.repository.CategoriaRepository;
import br.com.burgerexpress.catalogo.repository.ProdutoRepository;
import br.com.burgerexpress.cliente.entity.Cliente;
import br.com.burgerexpress.cliente.entity.Endereco;
import br.com.burgerexpress.cliente.repository.ClienteRepository;
import br.com.burgerexpress.cliente.repository.EnderecoRepository;
import br.com.burgerexpress.pedido.entity.StatusPedido;
import br.com.burgerexpress.pedido.service.PedidoConsulta;
import br.com.burgerexpress.pedido.service.PedidoWorkflowService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Parte 4: ciclo de vida e cancelamento. Cria os pedidos pela API real, usa os métodos públicos do
 * PedidoWorkflowService no lugar dos módulos de pagamento e entrega (que ainda não existem aqui) e
 * confere status HTTP, status do pedido e estoque no banco H2. Sem lambda nem stream.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:burgerexpress-workflow;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000")
@AutoConfigureMockMvc
class PedidoWorkflowApiIntegrationTest {

    private static final String ROTA = "/api/v1/pedidos";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private ClienteRepository clientes;
    @Autowired
    private EnderecoRepository enderecos;
    @Autowired
    private CategoriaRepository categorias;
    @Autowired
    private ProdutoRepository produtos;
    @Autowired
    private PedidoConsulta consulta;
    @Autowired
    private PedidoWorkflowService workflow;

    private Cliente cliente;
    private Endereco endereco;
    private Produto hamburguer;

    @BeforeEach
    void prepararDados() {
        jdbc.update("delete from itens_pedido");
        jdbc.update("delete from pedidos");
        jdbc.update("delete from produtos");
        jdbc.update("delete from categorias");
        jdbc.update("delete from enderecos");
        jdbc.update("delete from clientes");

        cliente = clientes.save(new Cliente("Maria", "maria@example.com", "27999998888"));
        endereco = enderecos.save(new Endereco(cliente, "29560000", "Rua A", "10", "Centro", "Guaçuí", null, true));
        Categoria categoria = categorias.save(new Categoria("Lanches", null));
        hamburguer = produtos.save(new Produto("Hambúrguer", null, new BigDecimal("10.15"), 5, categoria));
    }

    // ---------- fluxo válido ----------

    @Test
    void percorreOFluxoCompletoDoPagamentoAteAEntrega() throws Exception {
        long id = criarPedido(2);
        assertThat(estoque()).isEqualTo(3);

        workflow.confirmarPagamento(id);
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.CONFIRMADO);

        enviarStatus(id, "EM_PREPARACAO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("EM_PREPARACAO"))
                .andExpect(jsonPath("$.total").value(20.30));
        enviarStatus(id, "PRONTO_PARA_ENVIO")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PRONTO_PARA_ENVIO"));

        workflow.marcarEmEntrega(id);
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.EM_ENTREGA);
        workflow.marcarEntregue(id);

        mockMvc.perform(get(ROTA + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENTREGUE"));
        assertThat(estoque()).isEqualTo(3);
    }

    // ---------- saltos inválidos ----------

    @Test
    void rotaPatchRecusaQualquerStatusEnquantoOPagamentoNaoFoiConfirmado() throws Exception {
        long id = criarPedido(1);

        for (StatusPedido destino : StatusPedido.values()) {
            enviarStatus(id, destino.name())
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.title").value("Transição de status inválida"));
        }
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.AGUARDANDO_PAGAMENTO);
    }

    @Test
    void rotaPatchRecusaSaltosEDestinosReservadosAosOutrosModulos() throws Exception {
        long id = criarPedido(1);
        workflow.confirmarPagamento(id);

        String[] recusadosEmConfirmado = {"CONFIRMADO", "PRONTO_PARA_ENVIO", "EM_ENTREGA", "ENTREGUE",
                "CANCELADO", "AGUARDANDO_PAGAMENTO"};
        for (String destino : recusadosEmConfirmado) {
            enviarStatus(id, destino).andExpect(status().isConflict());
        }
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.CONFIRMADO);

        enviarStatus(id, "EM_PREPARACAO").andExpect(status().isOk());
        enviarStatus(id, "PRONTO_PARA_ENVIO").andExpect(status().isOk());

        enviarStatus(id, "EM_ENTREGA").andExpect(status().isConflict());
        enviarStatus(id, "ENTREGUE").andExpect(status().isConflict());
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.PRONTO_PARA_ENVIO);

        workflow.marcarEmEntrega(id);
        enviarStatus(id, "ENTREGUE").andExpect(status().isConflict());
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.EM_ENTREGA);
    }

    @Test
    void rejeitaCorpoInvalidoEPedidoInexistente() throws Exception {
        long id = criarPedido(1);

        enviarCorpo(id, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("status")));
        enviarCorpo(id, "{\"status\": \"VOADOR\"}").andExpect(status().isBadRequest());
        enviarCorpo(id, "").andExpect(status().isBadRequest());
        enviarStatus(Long.MAX_VALUE, "EM_PREPARACAO").andExpect(status().isNotFound());
        mockMvc.perform(post(ROTA + "/{id}/cancelamento", Long.MAX_VALUE)).andExpect(status().isNotFound());
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.AGUARDANDO_PAGAMENTO);
    }

    // ---------- cancelamento e devolução de estoque ----------

    @Test
    void cancelaPedidoAguardandoPagamentoEDevolveOEstoqueUmaUnicaVez() throws Exception {
        long id = criarPedido(2);
        assertThat(estoque()).isEqualTo(3);

        mockMvc.perform(post(ROTA + "/{id}/cancelamento", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        assertThat(estoque()).isEqualTo(5);

        mockMvc.perform(post(ROTA + "/{id}/cancelamento", id)).andExpect(status().isConflict());
        enviarStatus(id, "CONFIRMADO").andExpect(status().isConflict());
        assertThat(estoque()).isEqualTo(5);
        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.CANCELADO);
    }

    @Test
    void recusaCancelamentoDepoisDaConfirmacaoDoPagamento() throws Exception {
        long id = criarPedido(2);
        workflow.confirmarPagamento(id);

        mockMvc.perform(post(ROTA + "/{id}/cancelamento", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("AGUARDANDO_PAGAMENTO")));

        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.CONFIRMADO);
        assertThat(estoque()).isEqualTo(3);
    }

    @Test
    void doisCancelamentosSimultaneosDevolvemOEstoqueSomenteUmaVez() throws Exception {
        long id = criarPedido(2);
        assertThat(estoque()).isEqualTo(3);

        CountDownLatch prontos = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Future<Integer> primeiro = executor.submit(new CancelamentoConcorrente(id, prontos, inicio));
            Future<Integer> segundo = executor.submit(new CancelamentoConcorrente(id, prontos, inicio));
            boolean ambosProntos = prontos.await(10, TimeUnit.SECONDS);
            inicio.countDown();
            assertThat(ambosProntos).isTrue();
            assertThat(List.of(primeiro.get(15, TimeUnit.SECONDS), segundo.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(200, 409);
        }

        assertThat(statusDoPedido(id)).isEqualTo(StatusPedido.CANCELADO);
        assertThat(estoque()).isEqualTo(5);
    }

    // ---------- apoio ----------

    private long criarPedido(int quantidade) throws Exception {
        String corpo = """
                {"clienteId": %d, "enderecoId": %d, "observacoes": "Sem cebola",
                 "itens": [{"produtoId": %d, "quantidade": %d}]}
                """.formatted(cliente.getId(), endereco.getId(), hamburguer.getId(), quantidade);
        String resposta = mockMvc.perform(post(ROTA).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asLong();
    }

    private ResultActions enviarStatus(long id, String destino) throws Exception {
        return enviarCorpo(id, "{\"status\": \"" + destino + "\"}");
    }

    private ResultActions enviarCorpo(long id, String corpo) throws Exception {
        return mockMvc.perform(patch(ROTA + "/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private StatusPedido statusDoPedido(long id) {
        return consulta.buscarPorId(id).status();
    }

    private int estoque() {
        return produtos.findById(hamburguer.getId()).orElseThrow().getEstoque();
    }

    private class CancelamentoConcorrente implements Callable<Integer> {

        private final long pedidoId;
        private final CountDownLatch prontos;
        private final CountDownLatch inicio;

        CancelamentoConcorrente(long pedidoId, CountDownLatch prontos, CountDownLatch inicio) {
            this.pedidoId = pedidoId;
            this.prontos = prontos;
            this.inicio = inicio;
        }

        @Override
        public Integer call() throws Exception {
            prontos.countDown();
            if (!inicio.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("O teste não liberou o início dos cancelamentos.");
            }
            return mockMvc.perform(post(ROTA + "/{id}/cancelamento", pedidoId)).andReturn().getResponse().getStatus();
        }
    }
}
