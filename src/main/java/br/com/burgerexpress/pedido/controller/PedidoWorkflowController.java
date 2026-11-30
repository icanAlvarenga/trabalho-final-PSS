package br.com.burgerexpress.pedido.controller;

import br.com.burgerexpress.pedido.dto.AtualizarStatusPedidoRequest;
import br.com.burgerexpress.pedido.dto.PedidoResponse;
import br.com.burgerexpress.pedido.service.PedidoWorkflowService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Ciclo de vida do pedido. Só traduz HTTP; as regras ficam no PedidoWorkflowService e nos estados. */
@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoWorkflowController {

    private final PedidoWorkflowService workflowService;

    public PedidoWorkflowController(PedidoWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PatchMapping("/{id}/status")
    public PedidoResponse atualizarStatus(@PathVariable Long id,
                                          @Valid @RequestBody AtualizarStatusPedidoRequest request) {
        return workflowService.avancarStatus(id, request.status());
    }

    @PostMapping("/{id}/cancelamento")
    public PedidoResponse cancelar(@PathVariable Long id) {
        return workflowService.cancelar(id);
    }
}
