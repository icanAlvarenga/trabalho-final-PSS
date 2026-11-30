package br.com.burgerexpress.entrega.controller;

import br.com.burgerexpress.entrega.dto.AtualizarStatusEntregaRequest;
import br.com.burgerexpress.entrega.dto.CriarEntregaRequest;
import br.com.burgerexpress.entrega.dto.EntregaResponse;
import br.com.burgerexpress.entrega.service.EntregaService;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class EntregaController {

    private final EntregaService entregaService;

    public EntregaController(EntregaService entregaService) {
        this.entregaService = entregaService;
    }

    @PostMapping("/pedidos/{pedidoId}/entregas")
    public ResponseEntity<EntregaResponse> criarEntrega(
            @PathVariable Long pedidoId,
            @Valid @RequestBody(required = false) CriarEntregaRequest request) {
        EntregaResponse criada = entregaService.criarEntrega(pedidoId, request);
        URI location = URI.create("/api/v1/entregas/" + criada.id());
        return ResponseEntity.created(location).body(criada);
    }

    @GetMapping("/entregas/{id}")
    public ResponseEntity<EntregaResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(entregaService.buscarPorId(id));
    }

    @PatchMapping("/entregas/{id}/status")
    public ResponseEntity<EntregaResponse> atualizarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarStatusEntregaRequest request) {
        return ResponseEntity.ok(entregaService.atualizarStatus(id, request.status()));
    }
}