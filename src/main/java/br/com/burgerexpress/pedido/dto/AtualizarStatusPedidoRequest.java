package br.com.burgerexpress.pedido.dto;

import br.com.burgerexpress.pedido.entity.StatusPedido;
import jakarta.validation.constraints.NotNull;

/** Entrada do endpoint PATCH /api/v1/pedidos/{id}/status. */
public record AtualizarStatusPedidoRequest(
        @NotNull(message = "é obrigatório")
        StatusPedido status) {
}
