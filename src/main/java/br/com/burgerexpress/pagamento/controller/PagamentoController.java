package br.com.burgerexpress.pagamento.controller;

import br.com.burgerexpress.pagamento.dto.PagamentoRequest;
import br.com.burgerexpress.pagamento.dto.PagamentoResponse;
import br.com.burgerexpress.pagamento.service.PagamentoService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Somente protocolo HTTP: delega todas as regras ao PagamentoService. Pagamento SIMULADO. */
@RestController
@RequestMapping("/api/v1")
public class PagamentoController {

    private final PagamentoService pagamentoService;

    public PagamentoController(PagamentoService pagamentoService) {
        this.pagamentoService = pagamentoService;
    }

    /** Registra uma tentativa de pagamento simulado (aprovada ou recusada) para o pedido. */
    @PostMapping("/pedidos/{pedidoId}/pagamentos")
    public ResponseEntity<PagamentoResponse> pagar(@PathVariable Long pedidoId,
                                                   @Valid @RequestBody PagamentoRequest request) {
        PagamentoResponse criado = pagamentoService.processarPagamento(pedidoId, request);
        return ResponseEntity.created(URI.create("/api/v1/pagamentos/" + criado.id())).body(criado);
    }

    @GetMapping("/pagamentos/{id}")
    public PagamentoResponse obter(@PathVariable Long id) {
        return pagamentoService.consultarPagamento(id);
    }
}
